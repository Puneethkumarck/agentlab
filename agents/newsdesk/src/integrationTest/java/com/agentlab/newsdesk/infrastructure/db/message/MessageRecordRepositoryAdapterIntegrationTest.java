package com.agentlab.newsdesk.infrastructure.db.message;

import static java.time.ZoneOffset.UTC;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.NewsdeskIntegrationTest;
import com.agentlab.newsdesk.domain.message.MessageRecord;
import com.agentlab.newsdesk.domain.message.MessageStarter;
import com.agentlab.newsdesk.domain.message.Posting;
import com.agentlab.platform.run.RunId;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;

class MessageRecordRepositoryAdapterIntegrationTest extends NewsdeskIntegrationTest {

  private static final Instant STARTED = Instant.parse("2026-02-11T08:00:00Z");
  private static final Instant ENDED = STARTED.plusSeconds(2);
  private static final MessageRecord MESSAGE =
      new MessageRecord(
          UUID.randomUUID(),
          LocalDate.parse("2026-02-10"),
          "C1",
          MessageStarter.COMMAND,
          RunId.random());

  @Autowired private DSLContext sql;

  private MessageRecordRepositoryAdapter messages;
  private MessageRecordRepositoryAdapter later;

  @BeforeEach
  void startEmpty() {
    sql.execute("TRUNCATE newsdesk.digest_message");
    messages = new MessageRecordRepositoryAdapter(sql, Clock.fixed(STARTED, UTC));
    later = new MessageRecordRepositoryAdapter(sql, Clock.fixed(ENDED, UTC));
  }

  static Stream<Arguments> endings() {
    return Stream.of(
        Arguments.of(new Posting.Sent("1766142999.000001"), "SENT", "1766142999.000001"),
        Arguments.of(new Posting.Refused("is_archived"), "REFUSED", null),
        Arguments.of(new Posting.Unknown("HTTP 500"), "UNKNOWN", null));
  }

  @Test
  void shouldWriteEverythingKnownBeforeTheMessageIsSent() {
    // when
    messages.begin(MESSAGE);

    // then
    var row = sql.fetchSingle("SELECT * FROM newsdesk.digest_message");
    assertThat(row.intoMap())
        .containsAllEntriesOf(
            Map.of(
                "id",
                MESSAGE.id(),
                "channel",
                "C1",
                "started_by",
                "COMMAND",
                "status",
                "SENDING",
                "attempts",
                1,
                "run_id",
                MESSAGE.runId().value()))
        .containsEntry("slack_message_id", null);
    assertThat(row.get("news_day", LocalDate.class)).isEqualTo(MESSAGE.newsDay());
    assertThat(row.get("created_at", OffsetDateTime.class).toInstant()).isEqualTo(STARTED);
  }

  @ParameterizedTest
  @MethodSource("endings")
  void shouldAddHowItEnded(Posting posting, String status, String messageId) {
    // given
    messages.begin(MESSAGE);

    // when
    later.end(MESSAGE.id(), posting);

    // then
    var row = sql.fetchSingle("SELECT * FROM newsdesk.digest_message");
    assertThat(row.get("status", String.class)).isEqualTo(status);
    assertThat(row.get("slack_message_id", String.class)).isEqualTo(messageId);
    assertThat(row.get("updated_at", OffsetDateTime.class).toInstant()).isEqualTo(ENDED);
  }

  @Test
  void shouldEndAsUnknownOnlyWhatWasStillBeingSent() {
    // given
    var sent =
        new MessageRecord(
            UUID.randomUUID(), MESSAGE.newsDay(), "C1", MESSAGE.startedBy(), RunId.random());
    messages.begin(sent);
    messages.end(sent.id(), new Posting.Sent("1.1"));
    messages.begin(MESSAGE);

    // when
    var ended = later.endInterrupted();

    // then
    assertThat(ended).isEqualTo(1);
    assertThat(sql.fetch("SELECT id, status FROM newsdesk.digest_message").intoMap("id", "status"))
        .isEqualTo(Map.of(sent.id(), "SENT", MESSAGE.id(), "UNKNOWN"));
  }
}
