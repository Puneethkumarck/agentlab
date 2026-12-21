package com.agentlab.repodesk.infrastructure.db.spending;

import static com.agentlab.repodesk.infrastructure.db.Statements.typed;
import static org.jooq.impl.DSL.excluded;
import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.table;

import com.agentlab.repodesk.domain.channel.MessageRef;
import com.agentlab.repodesk.domain.channel.NoticeRepository;

import lombok.RequiredArgsConstructor;

import java.time.LocalDate;

import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NoticeRepositoryAdapter implements NoticeRepository {

  private static final Table<Record> NOTICE = table(name("repodesk", "cap_notice"));
  private static final Field<LocalDate> DAY = field(name("day"), LocalDate.class);
  private static final Field<String> CHANNEL = field(name("channel"), String.class);
  private static final Field<String> MESSAGE_TS = field(name("message_ts"), String.class);
  private static final Field<String> CLAIMED_BY =
      field(name("cap_notice", "message_ts"), String.class);

  private final DSLContext database;

  @Override
  public boolean claim(LocalDate day, MessageRef message) {
    return 1
        == typed(() ->
            database
                .insertInto(NOTICE)
                .set(DAY, day)
                .set(CHANNEL, message.channel())
                .set(MESSAGE_TS, message.timestamp())
                .onConflict(DAY, CHANNEL)
                .doUpdate()
                .set(MESSAGE_TS, excluded(MESSAGE_TS))
                .where(CLAIMED_BY.eq(excluded(MESSAGE_TS)))
                .execute());
  }

  @Override
  public void giveBack(LocalDate day, MessageRef message) {
    typed(() ->
        database
            .deleteFrom(NOTICE)
            .where(DAY.eq(day))
            .and(CHANNEL.eq(message.channel()))
            .and(MESSAGE_TS.eq(message.timestamp()))
            .execute());
  }
}
