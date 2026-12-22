package com.agentlab.newsdesk.infrastructure.db.digest;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.dayOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.draft;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.ORDINARY_DAY;
import static java.time.ZoneOffset.UTC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.newsdesk.NewsdeskIntegrationTest;
import com.agentlab.newsdesk.domain.digest.DigestKey;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.DraftDigest;
import com.agentlab.newsdesk.domain.digest.EditorVerdict;
import com.agentlab.newsdesk.domain.digest.StoredDigest;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.infrastructure.db.digest.mapper.DigestDocumentMapper;
import com.agentlab.platform.run.RunId;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class StoredDigestRepositoryAdapterIntegrationTest extends NewsdeskIntegrationTest {

  private static final DigestKey KEY = new DigestKey("day-hash", "select@v1");
  private static final NewsDay DAY = dayOf(ORDINARY_DAY);
  private static final Instant FIRST = Instant.parse("2026-02-11T06:00:00Z");
  private static final Instant LATER = Instant.parse("2026-02-12T06:00:00Z");
  private static final DigestRun.Answered ANSWERED =
      new DigestRun.Answered(
          RunId.random(), new DraftDigest(List.of(draft(3), draft(1, 2)), 0).citing(DAY, true));
  private static final DigestRun.NotFound NOT_FOUND = new DigestRun.NotFound(RunId.random());

  @Autowired private DSLContext sql;
  @Autowired private DigestDocumentMapper mapper;

  private StoredDigestRepositoryAdapter digests;

  @BeforeEach
  void startEmpty() {
    sql.execute("TRUNCATE newsdesk.stored_digest");
    digests = new StoredDigestRepositoryAdapter(sql, mapper, Clock.fixed(FIRST, UTC));
  }

  @Test
  void shouldReturnADigestWithItsItemsFromTheDay() {
    // given
    digests.save(KEY, ANSWERED);

    // when
    var stored = digests.find(KEY, DAY);

    // then
    assertThat(stored).contains(new StoredDigest(ANSWERED, FIRST));
  }

  @Test
  void shouldReturnANotFound() {
    // given
    digests.save(KEY, NOT_FOUND);

    // when
    var stored = digests.find(KEY, DAY);

    // then
    assertThat(stored).contains(new StoredDigest(NOT_FOUND, FIRST));
  }

  @Test
  void shouldKeepNeitherFeedTextNorTheEditorsVerdict() {
    // given
    var edited =
        new DigestRun.Answered(ANSWERED.runId(), ANSWERED.digest(), new EditorVerdict(true, 9, 0));

    // when
    digests.save(KEY, edited);

    // then
    assertThat(digests.find(KEY, DAY)).contains(new StoredDigest(ANSWERED, FIRST));
    assertThat(sql.fetchSingle("SELECT digest::text FROM newsdesk.stored_digest").get(0))
        .asString()
        .contains("\"items\": [1, 2]")
        .doesNotContain(DAY.items().getFirst().title(), DAY.items().getFirst().link().value());
  }

  @Test
  void shouldReplaceTheResultOfTheSameKey() {
    // given
    digests.save(KEY, ANSWERED);
    var later = new StoredDigestRepositoryAdapter(sql, mapper, Clock.fixed(LATER, UTC));

    // when
    later.save(KEY, NOT_FOUND);

    // then
    assertThat(digests.find(KEY, DAY)).contains(new StoredDigest(NOT_FOUND, LATER));
  }

  @Test
  void shouldNotReturnAResultOfOtherVersionsOrAnotherRequest() {
    // given
    digests.save(KEY, ANSWERED);

    // when
    var others =
        List.of(
            digests.find(new DigestKey(KEY.request(), "select@v2"), DAY),
            digests.find(new DigestKey("other-hash", KEY.versions()), DAY));

    // then
    assertThat(others).allMatch(stored -> stored.isEmpty());
  }

  @Test
  void shouldFindNothingWhenTheStoredDigestNamesATopicThatIsGone() {
    // given
    digests.save(KEY, ANSWERED);
    sql.execute(
        "UPDATE newsdesk.stored_digest SET digest = replace(digest::text, 'STABLECOIN', 'PAYMENTS')::jsonb");

    // when
    var stored = digests.find(KEY, DAY);

    // then
    assertThat(stored).isEmpty();
  }

  @Test
  void shouldFailToFindButNotToSaveWhenTheDatabaseIsDown() {
    // given
    var nowhere = new DriverManagerDataSource("jdbc:postgresql://localhost:1/none");
    var down =
        new StoredDigestRepositoryAdapter(
            DSL.using(nowhere, SQLDialect.POSTGRES), mapper, Clock.fixed(FIRST, UTC));

    // when/then
    assertThatThrownBy(() -> down.find(KEY, DAY)).isInstanceOf(RuntimeException.class);
    assertThatCode(() -> down.save(KEY, ANSWERED)).doesNotThrowAnyException();
  }
}
