package com.agentlab.newsdesk.infrastructure.db.message;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.max;
import static org.jooq.impl.DSL.min;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.select;
import static org.jooq.impl.DSL.selectOne;
import static org.jooq.impl.DSL.table;
import static org.jooq.impl.DSL.val;

import com.agentlab.newsdesk.domain.message.MessageRecord;
import com.agentlab.newsdesk.domain.message.MessageRecordRepository;
import com.agentlab.newsdesk.domain.message.MessageStarter;
import com.agentlab.newsdesk.domain.message.MessageStatus;
import com.agentlab.newsdesk.domain.message.Posting;

import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Select;
import org.jooq.Table;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MessageRecordRepositoryAdapter implements MessageRecordRepository {

  private static final Table<Record> MESSAGES = table(name("newsdesk", "digest_message"));
  private static final Field<UUID> ID = field(name("id"), UUID.class);
  private static final Field<LocalDate> NEWS_DAY = field(name("news_day"), LocalDate.class);
  private static final Field<String> CHANNEL = field(name("channel"), String.class);
  private static final Field<String> STARTED_BY = field(name("started_by"), String.class);
  private static final Field<String> STATUS = field(name("status"), String.class);
  private static final Field<Integer> ATTEMPTS = field(name("attempts"), Integer.class);
  private static final Field<UUID> RUN_ID = field(name("run_id"), UUID.class);
  private static final Field<String> SLACK_MESSAGE_ID =
      field(name("slack_message_id"), String.class);
  private static final Field<OffsetDateTime> CREATED_AT =
      field(name("created_at"), OffsetDateTime.class);
  private static final Field<OffsetDateTime> UPDATED_AT =
      field(name("updated_at"), OffsetDateTime.class);

  private static final List<Field<?>> COLUMNS =
      List.of(ID, NEWS_DAY, CHANNEL, STARTED_BY, STATUS, ATTEMPTS, RUN_ID, CREATED_AT, UPDATED_AT);

  private final DSLContext database;
  private final Clock clock;

  @Override
  public void begin(MessageRecord message) {
    database.insertInto(MESSAGES, COLUMNS).values(valuesOf(message)).execute();
  }

  @Override
  public boolean beginUnlessSent(MessageRecord message) {
    return database
            .insertInto(MESSAGES, COLUMNS)
            .select(select(valuesOf(message)).whereNotExists(sent(message.newsDay())))
            .onConflictDoNothing()
            .execute()
        == 1;
  }

  @Override
  public boolean isSent(LocalDate newsDay) {
    return database.fetchExists(sent(newsDay));
  }

  @Override
  public void end(UUID id, Posting posting) {
    database
        .update(MESSAGES)
        .set(STATUS, posting.status().name())
        .set(ATTEMPTS, posting.attempts())
        .set(SLACK_MESSAGE_ID, posting.messageId())
        .set(UPDATED_AT, OffsetDateTime.now(clock))
        .where(ID.eq(id))
        .execute();
  }

  @Override
  public List<MessageStarter> endInterrupted() {
    return database
        .update(MESSAGES)
        .set(STATUS, MessageStatus.UNKNOWN.name())
        .set(UPDATED_AT, OffsetDateTime.now(clock))
        .where(STATUS.eq(MessageStatus.SENDING.name()))
        .returning(STARTED_BY)
        .fetch(row -> MessageStarter.valueOf(row.get(STARTED_BY)));
  }

  @Override
  public Optional<Instant> lastDailySentAt(int daysBack) {
    var firstDayLookedAt =
        field("({0} AT TIME ZONE 'UTC')::date - {1}", LocalDate.class, UPDATED_AT, val(daysBack));
    var sentAt = min(UPDATED_AT).as("sent_at");
    var firstOfEachDay =
        select(sentAt)
            .from(MESSAGES)
            .where(
                STATUS.eq(MessageStatus.SENT.name()),
                STARTED_BY.eq(MessageStarter.JOB.name()).or(NEWS_DAY.ge(firstDayLookedAt)))
            .groupBy(NEWS_DAY)
            .asTable("first_of_each_day");
    return database
        .select(max(firstOfEachDay.field(sentAt)))
        .from(firstOfEachDay)
        .fetchOptional(0, OffsetDateTime.class)
        .map(OffsetDateTime::toInstant);
  }

  private static Select<?> sent(LocalDate newsDay) {
    return selectOne()
        .from(MESSAGES)
        .where(NEWS_DAY.eq(newsDay), STATUS.ne(MessageStatus.REFUSED.name()));
  }

  private List<Field<?>> valuesOf(MessageRecord message) {
    var now = OffsetDateTime.now(clock);
    var runId = message.runId();
    return List.of(
        val(message.id()),
        val(message.newsDay()),
        val(message.channel()),
        val(message.startedBy().name()),
        val(MessageStatus.SENDING.name()),
        val(1),
        val(runId == null ? null : runId.value(), UUID.class),
        val(now),
        val(now));
  }
}
