package com.agentlab.repodesk.infrastructure.db.delivery;

import static com.agentlab.repodesk.infrastructure.db.delivery.DeliveryTable.CHANGED_AT;
import static com.agentlab.repodesk.infrastructure.db.delivery.DeliveryTable.CHANNEL;
import static com.agentlab.repodesk.infrastructure.db.delivery.DeliveryTable.DELIVERY;
import static com.agentlab.repodesk.infrastructure.db.delivery.DeliveryTable.KIND;
import static com.agentlab.repodesk.infrastructure.db.delivery.DeliveryTable.MESSAGE_TS;
import static com.agentlab.repodesk.infrastructure.db.delivery.DeliveryTable.OFFER_ENDS_AT;
import static com.agentlab.repodesk.infrastructure.db.delivery.DeliveryTable.RECEIVED_AT;
import static com.agentlab.repodesk.infrastructure.db.delivery.DeliveryTable.REPLY_TS;
import static com.agentlab.repodesk.infrastructure.db.delivery.DeliveryTable.RUN_ID;
import static com.agentlab.repodesk.infrastructure.db.delivery.DeliveryTable.STATUS;
import static com.agentlab.repodesk.infrastructure.db.delivery.DeliveryTable.THREAD_TS;

import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.channel.Delivery;
import com.agentlab.repodesk.domain.channel.DeliveryEnd;
import com.agentlab.repodesk.domain.channel.DeliveryKind;
import com.agentlab.repodesk.domain.channel.DeliveryRepository;
import com.agentlab.repodesk.domain.channel.DeliveryStatus;
import com.agentlab.repodesk.domain.channel.MessageRef;
import com.agentlab.repodesk.domain.exceptions.DatabaseUnavailableException;

import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.jooq.exception.DataAccessException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DeliveryRepositoryAdapter implements DeliveryRepository {

  private final DSLContext database;
  private final Clock clock;
  private final RepodeskProperties properties;

  @Override
  public boolean save(Delivery delivery) {
    var message = delivery.message();
    var now = now();
    return 1
        == typed(() ->
            database
                .insertInto(DELIVERY)
                .set(CHANNEL, message.channel())
                .set(MESSAGE_TS, message.timestamp())
                .set(KIND, delivery.kind().name())
                .set(THREAD_TS, message.parent())
                .set(STATUS, delivery.status().name())
                .set(RECEIVED_AT, now)
                .set(CHANGED_AT, now)
                .onConflictDoNothing()
                .execute());
  }

  @Override
  public void working(Delivery delivery) {
    typed(() ->
        database
            .update(DELIVERY)
            .set(STATUS, DeliveryStatus.WORKING.name())
            .set(CHANGED_AT, now())
            .where(is(delivery).and(canBecome(DeliveryStatus.WORKING)))
            .execute());
  }

  @Override
  public void finish(Delivery delivery, DeliveryEnd end) {
    var run = end.run();
    typed(() ->
        database
            .update(DELIVERY)
            .set(STATUS, end.status().name())
            .set(REPLY_TS, end.reply())
            .set(RUN_ID, run == null ? null : run.value())
            .set(CHANGED_AT, now())
            .where(is(delivery).and(canBecome(end.status())))
            .execute());
  }

  @Override
  public void offer(Delivery delivery) {
    var now = now();
    typed(() ->
        database
            .update(DELIVERY)
            .set(STATUS, DeliveryStatus.OFFERED.name())
            .set(OFFER_ENDS_AT, now.plus(properties.offer().lifetime()))
            .set(CHANGED_AT, now)
            .where(is(delivery).and(canBecome(DeliveryStatus.OFFERED)))
            .execute());
  }

  @Override
  public Optional<Delivery> takeOffer(String channel, String timestamp) {
    var now = now();
    return typed(() ->
        database
            .update(DELIVERY)
            .set(STATUS, DeliveryStatus.WORKING.name())
            .set(CHANGED_AT, now)
            .where(CHANNEL.eq(channel))
            .and(MESSAGE_TS.eq(timestamp))
            .and(STATUS.eq(DeliveryStatus.OFFERED.name()))
            .and(OFFER_ENDS_AT.ge(now))
            .returning(CHANNEL, MESSAGE_TS, THREAD_TS, KIND, STATUS)
            .fetchOptional(DeliveryRepositoryAdapter::toDomain));
  }

  @Override
  public List<Delivery> unfinished() {
    return typed(() ->
        database
            .select(CHANNEL, MESSAGE_TS, THREAD_TS, KIND, STATUS)
            .from(DELIVERY)
            .where(statusIn(DeliveryStatus.unfinished()))
            .orderBy(MESSAGE_TS, KIND)
            .fetch(DeliveryRepositoryAdapter::toDomain));
  }

  @Override
  public Set<String> recordedReplies(String channel, List<String> timestamps) {
    return typed(() ->
        database
            .select(REPLY_TS)
            .from(DELIVERY)
            .where(CHANNEL.eq(channel))
            .and(REPLY_TS.in(timestamps))
            .fetchSet(REPLY_TS));
  }

  private OffsetDateTime now() {
    return OffsetDateTime.now(clock);
  }

  private static Condition canBecome(DeliveryStatus next) {
    return statusIn(next.previous());
  }

  private static Condition statusIn(Set<DeliveryStatus> statuses) {
    return STATUS.in(statuses.stream().map(DeliveryStatus::name).toList());
  }

  private static Condition is(Delivery delivery) {
    return CHANNEL
        .eq(delivery.message().channel())
        .and(MESSAGE_TS.eq(delivery.message().timestamp()))
        .and(KIND.eq(delivery.kind().name()));
  }

  private static Delivery toDomain(Record row) {
    return new Delivery(
        new MessageRef(row.get(CHANNEL), row.get(MESSAGE_TS), row.get(THREAD_TS)),
        DeliveryKind.valueOf(row.get(KIND)),
        DeliveryStatus.valueOf(row.get(STATUS)));
  }

  private static <T> T typed(Supplier<T> statement) {
    try {
      return statement.get();
    } catch (DataAccessException | org.springframework.dao.DataAccessException failure) {
      throw DatabaseUnavailableException.of(failure);
    }
  }
}
