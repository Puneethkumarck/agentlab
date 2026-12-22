package com.agentlab.coach.infrastructure.db.memory;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.table;

import com.agentlab.coach.domain.memory.Memory;
import com.agentlab.coach.domain.memory.MemoryKind;
import com.agentlab.coach.domain.memory.MemoryRepository;
import com.agentlab.coach.domain.memory.NewMemory;
import com.agentlab.coach.domain.session.Learner;
import com.agentlab.coach.domain.session.StudySession;
import com.agentlab.coach.domain.session.Turn;

import lombok.RequiredArgsConstructor;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class MemoryRepositoryAdapter implements MemoryRepository {

  private static final Table<Record> MEMORIES = table(name("coach", "memory"));
  private static final Field<UUID> ID = field(name("id"), UUID.class);
  private static final Field<Long> SEQ = field(name("seq"), Long.class);
  private static final Field<String> LEARNER = field(name("learner"), String.class);
  private static final Field<String> KIND = field(name("kind"), String.class);
  private static final Field<String> STATEMENT = field(name("statement"), String.class);
  private static final Field<String> QUOTE = field(name("quote"), String.class);
  private static final Field<String> SESSION = field(name("session_id"), String.class);
  private static final Field<Integer> TURN = field(name("turn"), Integer.class);
  private static final Field<OffsetDateTime> REMEMBERED_AT =
      field(name("remembered_at"), OffsetDateTime.class);
  private static final Field<OffsetDateTime> ENDED_AT =
      field(name("ended_at"), OffsetDateTime.class);
  private static final Field<UUID> SUPERSEDED_BY = field(name("superseded_by"), UUID.class);

  private final DSLContext database;

  @Override
  public List<Memory> all(Learner learner) {
    return database
        .selectFrom(MEMORIES)
        .where(LEARNER.eq(learner.name()))
        .orderBy(SEQ)
        .fetch(MemoryRepositoryAdapter::memory);
  }

  @Override
  @Transactional
  public void add(StudySession session, Turn turn, List<NewMemory> memories) {
    memories.forEach(memory -> add(session, turn, memory));
  }

  @Override
  public boolean delete(Learner learner, UUID id) {
    return database.deleteFrom(MEMORIES).where(ID.eq(id)).and(LEARNER.eq(learner.name())).execute()
        == 1;
  }

  @Override
  public void deleteAll(Learner learner) {
    database.deleteFrom(MEMORIES).where(LEARNER.eq(learner.name())).execute();
  }

  private void add(StudySession session, Turn turn, NewMemory memory) {
    var at = turn.at().atOffset(ZoneOffset.UTC);
    database
        .insertInto(MEMORIES)
        .set(ID, memory.id())
        .set(LEARNER, session.learner().name())
        .set(KIND, memory.kind().name())
        .set(STATEMENT, memory.statement())
        .set(QUOTE, memory.quote())
        .set(SESSION, session.id().toString())
        .set(TURN, turn.number())
        .set(REMEMBERED_AT, at)
        .execute();
    var replaced = memory.replaces();
    if (replaced != null) {
      database
          .update(MEMORIES)
          .set(ENDED_AT, at)
          .set(SUPERSEDED_BY, memory.id())
          .where(ID.eq(replaced))
          .and(LEARNER.eq(session.learner().name()))
          .and(ENDED_AT.isNull())
          .execute();
    }
  }

  private static Memory memory(Record row) {
    var ended = row.get(ENDED_AT);
    return Memory.builder()
        .id(row.get(ID))
        .learner(new Learner(row.get(LEARNER)))
        .kind(MemoryKind.valueOf(row.get(KIND)))
        .statement(row.get(STATEMENT))
        .quote(row.get(QUOTE))
        .session(UUID.fromString(row.get(SESSION)))
        .turn(row.get(TURN))
        .rememberedAt(row.get(REMEMBERED_AT).toInstant())
        .endedAt(ended == null ? null : ended.toInstant())
        .supersededBy(row.get(SUPERSEDED_BY))
        .build();
  }
}
