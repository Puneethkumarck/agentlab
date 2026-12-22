package com.agentlab.coach.infrastructure.db.session;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.table;

import com.agentlab.coach.domain.exceptions.SessionAlreadyOpenException;
import com.agentlab.coach.domain.exceptions.SessionClosedException;
import com.agentlab.coach.domain.exceptions.SessionNotFoundException;
import com.agentlab.coach.domain.exceptions.TurnInProgressException;
import com.agentlab.coach.domain.exceptions.TurnNotStoredException;
import com.agentlab.coach.domain.session.HeldSession;
import com.agentlab.coach.domain.session.Learner;
import com.agentlab.coach.domain.session.StudySession;
import com.agentlab.coach.domain.session.StudySessionRepository;
import com.agentlab.coach.domain.session.Turn;
import com.agentlab.platform.run.RunId;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.jspecify.annotations.Nullable;
import org.springframework.ai.session.EventFilter;
import org.springframework.ai.session.Session;
import org.springframework.ai.session.jdbc.JdbcSessionRepository;
import org.springframework.core.NestedRuntimeException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class StudySessionRepositoryAdapter implements StudySessionRepository {

  private static final Table<Record> SESSIONS = table(name("coach", "learner_session"));
  private static final Field<String> ID = field(name("id"), String.class);
  private static final Field<String> LEARNER = field(name("learner"), String.class);
  private static final Field<OffsetDateTime> OPENED_AT =
      field(name("opened_at"), OffsetDateTime.class);
  private static final Field<OffsetDateTime> CLOSED_AT =
      field(name("closed_at"), OffsetDateTime.class);
  private static final Field<UUID> HELD_BY = field(name("held_by"), UUID.class);
  private static final Field<OffsetDateTime> HELD_UNTIL =
      field(name("held_until"), OffsetDateTime.class);

  private final DSLContext database;
  private final JdbcSessionRepository sessionLog;
  private final Clock clock;

  @Override
  @Transactional
  public StudySession open(Learner learner) {
    var now = now();
    var session =
        StudySession.builder()
            .id(UUID.randomUUID())
            .learner(learner)
            .openedAt(now.toInstant())
            .turns(List.of())
            .build();
    sessionLog.saveIfAbsent(
        Session.builder().id(session.id().toString()).createdAt(session.openedAt()).build());
    var opened =
        database
            .insertInto(SESSIONS)
            .set(ID, session.id().toString())
            .set(LEARNER, learner.name())
            .set(OPENED_AT, now)
            .onConflict(LEARNER)
            .where(CLOSED_AT.isNull())
            .doNothing()
            .execute();
    if (opened == 0) {
      throw SessionAlreadyOpenException.of(openSessionOf(learner));
    }
    return session;
  }

  @Override
  @Transactional(readOnly = true)
  public StudySession read(Learner learner, UUID id) {
    var row =
        database
            .selectFrom(SESSIONS)
            .where(ID.eq(id.toString()))
            .and(LEARNER.eq(learner.name()))
            .fetchOne();
    return session(found(row, id));
  }

  @Override
  @Transactional
  public StudySession close(Learner learner, UUID id) {
    var row = locked(learner, id);
    if (row.get(CLOSED_AT) == null) {
      refuseWhileHeld(row, id);
      row.set(CLOSED_AT, now());
      database
          .update(SESSIONS)
          .set(CLOSED_AT, row.get(CLOSED_AT))
          .setNull(HELD_BY)
          .setNull(HELD_UNTIL)
          .where(ID.eq(id.toString()))
          .execute();
    }
    return session(row);
  }

  @Override
  @Transactional
  public HeldSession hold(Learner learner, UUID id, Duration lease) {
    var runId = RunId.random();
    var row = locked(learner, id);
    if (row.get(CLOSED_AT) != null) {
      throw SessionClosedException.of(id);
    }
    refuseWhileHeld(row, id);
    database
        .update(SESSIONS)
        .set(HELD_BY, runId.value())
        .set(HELD_UNTIL, now().plus(lease))
        .where(ID.eq(id.toString()))
        .execute();
    return new HeldSession(session(row), runId, sessionLog.getEventVersion(id.toString()));
  }

  @Override
  @Transactional
  public void store(HeldSession held, Turn turn) {
    if (!endHold(held)) {
      throw TurnNotStoredException.holdLost(held);
    }
    var id = held.session().id();
    if (!sessionLog.appendEvents(id.toString(), TurnEvents.of(id, turn), held.version())) {
      throw TurnNotStoredException.logChanged(held);
    }
  }

  @Override
  public void release(HeldSession held) {
    try {
      endHold(held);
    } catch (NestedRuntimeException | org.jooq.exception.DataAccessException failure) {
      log.warn(
          "Run {} could not release the session {}; its lease ends by itself",
          held.runId(),
          held.session().id(),
          failure);
    }
  }

  private boolean endHold(HeldSession held) {
    return database
            .update(SESSIONS)
            .setNull(HELD_BY)
            .setNull(HELD_UNTIL)
            .where(ID.eq(held.session().id().toString()))
            .and(HELD_BY.eq(held.runId().value()))
            .execute()
        == 1;
  }

  private Record locked(Learner learner, UUID id) {
    var row =
        database
            .selectFrom(SESSIONS)
            .where(ID.eq(id.toString()))
            .and(LEARNER.eq(learner.name()))
            .forUpdate()
            .fetchOne();
    return found(row, id);
  }

  private static Record found(@Nullable Record row, UUID id) {
    return Optional.ofNullable(row).orElseThrow(() -> SessionNotFoundException.of(id));
  }

  private void refuseWhileHeld(Record row, UUID id) {
    var until = row.get(HELD_UNTIL);
    if (until != null && until.isAfter(now())) {
      throw TurnInProgressException.of(id);
    }
  }

  private Optional<UUID> openSessionOf(Learner learner) {
    return database
        .select(ID)
        .from(SESSIONS)
        .where(LEARNER.eq(learner.name()))
        .and(CLOSED_AT.isNull())
        .fetchOptional(ID)
        .map(UUID::fromString);
  }

  private StudySession session(Record row) {
    var closedAt = row.get(CLOSED_AT);
    return StudySession.builder()
        .id(UUID.fromString(row.get(ID)))
        .learner(new Learner(row.get(LEARNER)))
        .openedAt(row.get(OPENED_AT).toInstant())
        .closedAt(closedAt == null ? null : closedAt.toInstant())
        .turns(TurnEvents.turns(sessionLog.findEvents(row.get(ID), EventFilter.all())))
        .build();
  }

  private OffsetDateTime now() {
    return OffsetDateTime.ofInstant(clock.instant().truncatedTo(ChronoUnit.MICROS), ZoneOffset.UTC);
  }
}
