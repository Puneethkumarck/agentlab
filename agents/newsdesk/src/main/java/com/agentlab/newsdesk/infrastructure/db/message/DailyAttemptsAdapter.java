package com.agentlab.newsdesk.infrastructure.db.message;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.table;

import com.agentlab.newsdesk.domain.message.DailyAttempts;

import lombok.RequiredArgsConstructor;

import java.time.LocalDate;

import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DailyAttemptsAdapter implements DailyAttempts {

  private static final Table<Record> COUNTS = table(name("newsdesk", "daily_message_attempt"));
  private static final Field<LocalDate> NEWS_DAY = field(name("news_day"), LocalDate.class);
  private static final Field<Integer> ATTEMPTS = field(name("attempts"), Integer.class);
  private static final Field<Integer> COUNTED =
      field(name("newsdesk", "daily_message_attempt", "attempts"), Integer.class);

  private final DSLContext database;

  @Override
  public int of(LocalDate newsDay) {
    return database
        .select(ATTEMPTS)
        .from(COUNTS)
        .where(NEWS_DAY.eq(newsDay))
        .fetchOptional(ATTEMPTS)
        .orElse(0);
  }

  @Override
  public int count(LocalDate newsDay) {
    return database
        .insertInto(COUNTS)
        .set(NEWS_DAY, newsDay)
        .set(ATTEMPTS, 1)
        .onConflict(NEWS_DAY)
        .doUpdate()
        .set(ATTEMPTS, COUNTED.plus(1))
        .returning(ATTEMPTS)
        .fetchSingle(ATTEMPTS);
  }
}
