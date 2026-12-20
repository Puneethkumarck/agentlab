package com.agentlab.repodesk.infrastructure.db.feedback;

import static com.agentlab.repodesk.infrastructure.db.Statements.typed;
import static com.agentlab.repodesk.infrastructure.db.delivery.DeliveryTable.CHANGED_AT;
import static com.agentlab.repodesk.infrastructure.db.delivery.DeliveryTable.CHANNEL;
import static com.agentlab.repodesk.infrastructure.db.delivery.DeliveryTable.DELIVERY;
import static com.agentlab.repodesk.infrastructure.db.delivery.DeliveryTable.MESSAGE_TS;
import static com.agentlab.repodesk.infrastructure.db.delivery.DeliveryTable.RECEIVED_AT;
import static com.agentlab.repodesk.infrastructure.db.delivery.DeliveryTable.REPLY_TS;
import static com.agentlab.repodesk.infrastructure.db.delivery.DeliveryTable.RUN_ID;
import static com.agentlab.repodesk.infrastructure.db.delivery.DeliveryTable.THREAD_TS;
import static org.jooq.impl.DSL.coalesce;
import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.table;
import static org.jooq.impl.DSL.val;

import com.agentlab.platform.run.RunId;
import com.agentlab.repodesk.domain.channel.Reaction;
import com.agentlab.repodesk.domain.feedback.Downvoted;
import com.agentlab.repodesk.domain.feedback.FeedbackRepository;
import com.agentlab.repodesk.domain.feedback.Thumb;

import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeedbackRepositoryAdapter implements FeedbackRepository {

  private static final Table<Record> FEEDBACK = table(name("repodesk", "feedback"));
  private static final Field<String> PERSON = field(name("person"), String.class);
  private static final Field<String> THUMB = field(name("thumb"), String.class);
  private static final Field<OffsetDateTime> GIVEN_AT =
      field(name("given_at"), OffsetDateTime.class);
  private static final Table<Record> F = FEEDBACK.as("f");
  private static final Table<Record> D = DELIVERY.as("d");
  private static final Field<Integer> PEOPLE = DSL.count().as("people");
  private static final Field<String> PARENT =
      coalesce(of(D, THREAD_TS), of(D, MESSAGE_TS)).as("parent");

  private final DSLContext database;
  private final Clock clock;

  @Override
  public boolean save(Reaction reaction, Thumb thumb) {
    return 1
        == typed(() ->
            database
                .insertInto(FEEDBACK, CHANNEL, REPLY_TS, PERSON, THUMB, RUN_ID, GIVEN_AT)
                .select(
                    database
                        .select(
                            CHANNEL,
                            REPLY_TS,
                            val(reaction.user()),
                            val(thumb.name()),
                            RUN_ID,
                            val(OffsetDateTime.now(clock)))
                        .from(DELIVERY)
                        .where(CHANNEL.eq(reaction.channel()))
                        .and(REPLY_TS.eq(reaction.message()))
                        .and(RUN_ID.isNotNull()))
                .onConflictDoNothing()
                .execute());
  }

  @Override
  public boolean remove(Reaction reaction, Thumb thumb) {
    return 1
        == typed(() ->
            database
                .deleteFrom(FEEDBACK)
                .where(CHANNEL.eq(reaction.channel()))
                .and(REPLY_TS.eq(reaction.message()))
                .and(PERSON.eq(reaction.user()))
                .and(is(thumb))
                .execute());
  }

  @Override
  public int count(Thumb thumb) {
    return typed(() -> database.fetchCount(FEEDBACK, is(thumb)));
  }

  @Override
  public List<Downvoted> downvoted() {
    return typed(() ->
        database
            .select(
                of(D, CHANNEL),
                PARENT,
                of(D, REPLY_TS),
                of(D, RUN_ID),
                of(D, RECEIVED_AT),
                of(D, CHANGED_AT),
                PEOPLE)
            .from(F)
            .join(D)
            .on(of(F, CHANNEL).eq(of(D, CHANNEL)))
            .and(of(F, REPLY_TS).eq(of(D, REPLY_TS)))
            .where(of(F, THUMB).eq(Thumb.DOWN.name()))
            .groupBy(
                of(D, CHANNEL),
                of(D, THREAD_TS),
                of(D, MESSAGE_TS),
                of(D, REPLY_TS),
                of(D, RUN_ID),
                of(D, RECEIVED_AT),
                of(D, CHANGED_AT))
            .orderBy(of(D, CHANGED_AT).desc())
            .fetch(FeedbackRepositoryAdapter::toDomain));
  }

  private static Condition is(Thumb thumb) {
    return THUMB.eq(thumb.name());
  }

  private static <T> Field<T> of(Table<Record> table, Field<T> column) {
    return field(name(table.getName(), column.getName()), column.getDataType());
  }

  private static Downvoted toDomain(Record row) {
    return new Downvoted(
        row.get(of(D, CHANNEL)),
        row.get(PARENT),
        row.get(of(D, REPLY_TS)),
        new RunId(row.get(of(D, RUN_ID))),
        row.get(of(D, RECEIVED_AT)).toInstant(),
        row.get(of(D, CHANGED_AT)).toInstant(),
        row.get(PEOPLE));
  }
}
