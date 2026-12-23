package com.agentlab.newsdesk.infrastructure.db.message;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.table;

import com.agentlab.newsdesk.domain.message.RequestCounter;

import lombok.RequiredArgsConstructor;

import java.time.LocalDate;

import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RequestCounterAdapter implements RequestCounter {

  private static final Table<Record> COUNTS = table(name("newsdesk", "digest_request_count"));
  private static final Field<LocalDate> UTC_DAY = field(name("utc_day"), LocalDate.class);
  private static final Field<Integer> REQUESTS = field(name("requests"), Integer.class);
  private static final Field<Integer> COUNTED =
      field(name("newsdesk", "digest_request_count", "requests"), Integer.class);

  private final DSLContext database;

  @Override
  public boolean countUpTo(LocalDate day, int limit) {
    return database
            .insertInto(COUNTS)
            .set(UTC_DAY, day)
            .set(REQUESTS, 1)
            .onConflict(UTC_DAY)
            .doUpdate()
            .set(REQUESTS, COUNTED.plus(1))
            .where(COUNTED.lt(limit))
            .execute()
        == 1;
  }
}
