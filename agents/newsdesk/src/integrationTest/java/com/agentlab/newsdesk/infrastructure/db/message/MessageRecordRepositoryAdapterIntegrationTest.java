package com.agentlab.newsdesk.infrastructure.db.message;

import static java.time.ZoneOffset.UTC;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.NewsdeskIntegrationTest;
import com.agentlab.newsdesk.domain.message.MessageRecord;
import com.agentlab.newsdesk.domain.message.MessageStarter;
import com.agentlab.newsdesk.domain.message.Posting;
import com.agentlab.platform.run.RunId;

import java.sql.Date;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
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

  private static final MessageRecord BY_THE_JOB =
      new MessageRecord(
          UUID.randomUUID(), MESSAGE.newsDay(), "C1", MessageStarter.JOB, RunId.random());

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
        Arguments.of(new Posting.Sent("1766142999.000001", 2), "SENT", 2, "1766142999.000001"),
        Arguments.of(new Posting.Refused("is_archived", 1), "REFUSED", 1, null),
        Arguments.of(new Posting.Unknown("HTTP 500", 3), "UNKNOWN", 3, null));
  }

  @Test
  void shouldWriteEverythingKnownBeforeTheMessageIsSent() {
    // when
    messages.begin(MESSAGE);

    // then
    var row = sql.fetchSingle("SELECT * FROM newsdesk.digest_message").intoMap();
    var expected = new HashMap<String, Object>();
    expected.put("id", MESSAGE.id());
    expected.put("news_day", Date.valueOf(MESSAGE.newsDay()));
    expected.put("channel", "C1");
    expected.put("started_by", "COMMAND");
    expected.put("status", "SENDING");
    expected.put("attempts", 1);
    expected.put("run_id", MESSAGE.runId().value());
    expected.put("slack_message_id", null);
    expected.put("created_at", OffsetDateTime.ofInstant(STARTED, ZoneId.systemDefault()));
    expected.put("updated_at", OffsetDateTime.ofInstant(STARTED, ZoneId.systemDefault()));
    assertThat(row).isEqualTo(expected);
  }

  @ParameterizedTest
  @MethodSource("endings")
  void shouldAddHowItEnded(Posting posting, String status, int attempts, String messageId) {
    // given
    messages.begin(MESSAGE);

    // when
    later.end(MESSAGE.id(), posting);

    // then
    var row =
        sql.fetchSingle(
            "SELECT status, attempts, slack_message_id, updated_at FROM newsdesk.digest_message");
    assertThat(row.intoList())
        .containsExactly(
            status, attempts, messageId, OffsetDateTime.ofInstant(ENDED, ZoneId.systemDefault()));
  }

  @Test
  void shouldEndAsUnknownOnlyWhatWasStillBeingSent() {
    // given
    var sent =
        new MessageRecord(
            UUID.randomUUID(), MESSAGE.newsDay(), "C1", MESSAGE.startedBy(), RunId.random());
    messages.begin(sent);
    messages.end(sent.id(), new Posting.Sent("1.1", 1));
    messages.begin(MESSAGE);

    // when
    var ended = later.endInterrupted();

    // then
    assertThat(ended).containsExactly(MESSAGE.startedBy());
    assertThat(sql.fetch("SELECT id, status FROM newsdesk.digest_message").intoMap("id", "status"))
        .isEqualTo(Map.of(sent.id(), "SENT", MESSAGE.id(), "UNKNOWN"));
  }

  @ParameterizedTest
  @EnumSource(MessageStarter.class)
  void shouldCountADayAsSentWhileItsMessageIsBeingSent(MessageStarter startedBy) {
    // given
    var other =
        new MessageRecord(UUID.randomUUID(), MESSAGE.newsDay(), "C1", startedBy, RunId.random());

    // when
    messages.begin(other);

    // then
    assertThat(messages.isSent(MESSAGE.newsDay())).isTrue();
    assertThat(messages.isSent(MESSAGE.newsDay().plusDays(1))).isFalse();
    assertThat(messages.beginUnlessSent(BY_THE_JOB)).isFalse();
  }

  @ParameterizedTest
  @MethodSource("endings")
  void shouldBeginAgainOnlyAfterARefusal(
      Posting posting, String status, int attempts, String messageId) {
    // given
    messages.begin(MESSAGE);
    messages.end(MESSAGE.id(), posting);

    // when
    var begun = messages.beginUnlessSent(BY_THE_JOB);

    // then
    assertThat(begun).isEqualTo("REFUSED".equals(status));
  }

  @Test
  void shouldBeginOneOfManyAtOnceForTheJob() throws InterruptedException {
    // given
    List<Callable<Boolean>> jobs =
        IntStream.range(0, 20)
            .<Callable<Boolean>>mapToObj(_ ->
                () ->
                    messages.beginUnlessSent(
                        new MessageRecord(
                            UUID.randomUUID(),
                            MESSAGE.newsDay(),
                            "C1",
                            MessageStarter.JOB,
                            RunId.random())))
            .toList();

    // when
    try (var threads = Executors.newFixedThreadPool(4)) {
      var begun = threads.invokeAll(jobs);

      // then
      assertThat(begun).extracting(Future::resultNow).filteredOn(begins -> begins).hasSize(1);
    }
  }

  @Test
  void shouldCountALineWithoutARunAsSent() {
    // given
    var line =
        new MessageRecord(UUID.randomUUID(), MESSAGE.newsDay(), "C1", MessageStarter.JOB, null);

    // when
    var begun = messages.beginUnlessSent(line);

    // then
    assertThat(begun).isTrue();
    assertThat(messages.isSent(MESSAGE.newsDay())).isTrue();
  }

  @ParameterizedTest
  @CsvSource({
    "JOB, 10, SENT, true",
    "COMMAND, 4, SENT, true",
    "COMMAND, 5, SENT, false",
    "JOB, 1, REFUSED, false",
    "JOB, 1, UNKNOWN, false"
  })
  void shouldTellWhenTheLastDailyMessageWasSent(
      MessageStarter startedBy, int daysAgo, String status, boolean daily) {
    // given
    var sentAt = Instant.parse("2026-02-12T23:30:00Z");
    sql.execute(
        """
        INSERT INTO newsdesk.digest_message
        VALUES (gen_random_uuid(), date '2026-02-12' - ?, 'C1', ?, ?, 1, NULL, NULL,
                ?::timestamptz, ?::timestamptz)
        """,
        daysAgo,
        startedBy.name(),
        status,
        sentAt.toString(),
        sentAt.toString());

    // when
    var last = messages.lastDailySentAt(4);

    // then
    assertThat(last).isEqualTo(daily ? Optional.of(sentAt) : Optional.empty());
  }

  @Test
  void shouldNotTakeASecondMessageForADayForANewDailyMessage() {
    // given
    sql.execute(
        """
        INSERT INTO newsdesk.digest_message
        VALUES (gen_random_uuid(), '2026-02-10', 'C1', 'JOB', 'SENT', 1, NULL, NULL,
                '2026-02-11T07:00:00Z', '2026-02-11T07:00:00Z'),
               (gen_random_uuid(), '2026-02-10', 'C1', 'COMMAND', 'SENT', 1, NULL, NULL,
                '2026-02-14T09:00:00Z', '2026-02-14T09:00:00Z')
        """);

    // when
    var last = messages.lastDailySentAt(4);

    // then
    assertThat(last).contains(Instant.parse("2026-02-11T07:00:00Z"));
  }
}
