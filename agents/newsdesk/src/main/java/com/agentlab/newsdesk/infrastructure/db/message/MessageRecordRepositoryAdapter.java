package com.agentlab.newsdesk.infrastructure.db.message;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.table;

import com.agentlab.newsdesk.domain.message.MessageRecord;
import com.agentlab.newsdesk.domain.message.MessageRecordRepository;
import com.agentlab.newsdesk.domain.message.MessageStatus;
import com.agentlab.newsdesk.domain.message.Posting;

import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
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

  private final DSLContext database;
  private final Clock clock;

  @Override
  public void begin(MessageRecord message) {
    var now = OffsetDateTime.now(clock);
    database
        .insertInto(MESSAGES)
        .set(ID, message.id())
        .set(NEWS_DAY, message.newsDay())
        .set(CHANNEL, message.channel())
        .set(STARTED_BY, message.startedBy().name())
        .set(STATUS, MessageStatus.SENDING.name())
        .set(ATTEMPTS, 1)
        .set(RUN_ID, message.runId().value())
        .set(CREATED_AT, now)
        .set(UPDATED_AT, now)
        .execute();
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
  public int endInterrupted() {
    return database
        .update(MESSAGES)
        .set(STATUS, MessageStatus.UNKNOWN.name())
        .set(UPDATED_AT, OffsetDateTime.now(clock))
        .where(STATUS.eq(MessageStatus.SENDING.name()))
        .execute();
  }
}
