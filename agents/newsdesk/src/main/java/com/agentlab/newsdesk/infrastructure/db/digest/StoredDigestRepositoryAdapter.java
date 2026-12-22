package com.agentlab.newsdesk.infrastructure.db.digest;

import static org.jooq.impl.DSL.excluded;
import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.table;

import com.agentlab.newsdesk.domain.digest.DigestKey;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.StoredDigest;
import com.agentlab.newsdesk.domain.digest.StoredDigestRepository;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.infrastructure.db.digest.mapper.DigestDocumentMapper;
import com.agentlab.platform.run.RunId;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.JSONB;
import org.jooq.Record;
import org.jooq.Table;
import org.jooq.exception.DataAccessException;
import org.jspecify.annotations.Nullable;
import org.springframework.core.NestedRuntimeException;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class StoredDigestRepositoryAdapter implements StoredDigestRepository {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final Table<Record> STORED = table(name("newsdesk", "stored_digest"));
  private static final Field<String> REQUEST = field(name("request"), String.class);
  private static final Field<String> VERSIONS = field(name("versions"), String.class);
  private static final Field<UUID> RUN_ID = field(name("run_id"), UUID.class);
  private static final Field<OffsetDateTime> BUILT_AT =
      field(name("built_at"), OffsetDateTime.class);
  private static final Field<String> OUTCOME = field(name("outcome"), String.class);
  private static final Field<JSONB> DIGEST = field(name("digest"), JSONB.class);

  private final DSLContext database;
  private final DigestDocumentMapper mapper;
  private final Clock clock;

  @Override
  public Optional<StoredDigest> find(DigestKey key, NewsDay day) {
    return database
        .selectFrom(STORED)
        .where(REQUEST.eq(key.request()))
        .and(VERSIONS.eq(key.versions()))
        .fetchOptional()
        .flatMap(row -> stored(row, day));
  }

  private Optional<StoredDigest> stored(Record row, NewsDay day) {
    var runId = new RunId(row.get(RUN_ID));
    try {
      return Optional.of(
          new StoredDigest(run(runId, row.get(DIGEST), day), row.get(BUILT_AT).toInstant()));
    } catch (JacksonException unreadable) {
      log.warn("The stored result of run {} can no longer be read", runId, unreadable);
      return Optional.empty();
    }
  }

  @Override
  public void save(DigestKey key, DigestRun.Storable run) {
    try {
      database
          .insertInto(STORED)
          .set(REQUEST, key.request())
          .set(VERSIONS, key.versions())
          .set(RUN_ID, run.runId().value())
          .set(BUILT_AT, OffsetDateTime.now(clock))
          .set(OUTCOME, run.outcome().name())
          .set(DIGEST, documentOf(run))
          .onConflict(REQUEST, VERSIONS)
          .doUpdate()
          .set(RUN_ID, excluded(RUN_ID))
          .set(BUILT_AT, excluded(BUILT_AT))
          .set(OUTCOME, excluded(OUTCOME))
          .set(DIGEST, excluded(DIGEST))
          .execute();
    } catch (DataAccessException | NestedRuntimeException failure) {
      log.warn("run {} could not store its result", run.runId(), failure);
    }
  }

  private @Nullable JSONB documentOf(DigestRun.Storable run) {
    return switch (run) {
      case DigestRun.Answered answered ->
          JSONB.valueOf(JSON.writeValueAsString(mapper.toDocument(answered.digest())));
      case DigestRun.NotFound _ -> null;
    };
  }

  private DigestRun.Storable run(RunId id, @Nullable JSONB digest, NewsDay day) {
    if (digest == null) {
      return new DigestRun.NotFound(id);
    }
    var document = JSON.readValue(digest.data(), DigestDocument.class);
    return new DigestRun.Answered(
        id, mapper.toDraft(document).citing(day, document.storiesNotShownApproximate()));
  }
}
