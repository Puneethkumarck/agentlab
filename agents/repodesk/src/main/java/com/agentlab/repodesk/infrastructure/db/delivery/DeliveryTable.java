package com.agentlab.repodesk.infrastructure.db.delivery;

import static lombok.AccessLevel.PRIVATE;
import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.table;

import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;

@NoArgsConstructor(access = PRIVATE)
public final class DeliveryTable {

  public static final Table<Record> DELIVERY = table(name("repodesk", "delivery"));
  public static final Field<String> CHANNEL = field(name("channel"), String.class);
  public static final Field<String> MESSAGE_TS = field(name("message_ts"), String.class);
  public static final Field<String> KIND = field(name("kind"), String.class);
  public static final Field<String> THREAD_TS = field(name("thread_ts"), String.class);
  public static final Field<String> STATUS = field(name("status"), String.class);
  public static final Field<String> REPLY_TS = field(name("reply_ts"), String.class);
  public static final Field<UUID> RUN_ID = field(name("run_id"), UUID.class);
  public static final Field<OffsetDateTime> OFFER_ENDS_AT =
      field(name("offer_ends_at"), OffsetDateTime.class);
  public static final Field<OffsetDateTime> RECEIVED_AT =
      field(name("received_at"), OffsetDateTime.class);
  public static final Field<OffsetDateTime> CHANGED_AT =
      field(name("changed_at"), OffsetDateTime.class);
}
