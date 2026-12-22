package com.agentlab.coach.infrastructure.db.session;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.table;

import com.agentlab.coach.domain.exceptions.TurnNotStoredException;
import com.agentlab.coach.domain.session.ForkPoint;
import com.agentlab.coach.domain.session.HeldSession;
import com.agentlab.coach.domain.session.Learner;
import com.agentlab.coach.domain.session.SessionState;
import com.agentlab.coach.domain.session.StudySession;
import com.agentlab.coach.domain.session.StudySessionRepository;
import com.agentlab.coach.domain.session.Summary;
import com.agentlab.coach.domain.session.Turn;
import com.agentlab.coach.infrastructure.db.LearnerLock;
import com.agentlab.platform.run.RunId;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.jspecify.annotations.Nullable;
import org.springframework.ai.session.EventFilter;
import org.springframework.ai.session.Session;
import org.springframework.ai.session.SessionEvent;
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
  private static final Field<String> FORKED_FROM = field(name("forked_from"), String.class);
  private static final Field<Integer> FORKED_AFTER_TURN =
      field(name("forked_after_turn"), Integer.class);

  private static final Field<Integer> EPISODE_ATTEMPTS_LEFT =
      field(name("episode_attempts_left"), Integer.class);

  private static final long EMPTY_LOG = 0;
  private static final int EPISODE_ATTEMPTS = 3;

  private final DSLContext database;
  private final LearnerLock learnerLock;
  private final JdbcSessionRepository sessionLog;
  private final Clock clock;

  @Override
  @Transactional
  public StudySession open(Learner learner) {
    learnerLock.hold(learner);
    var session =
        StudySession.builder()
            .id(UUID.randomUUID())
            .learner(learner)
            .openedAt(now())
            .turns(List.of())
            .summaries(List.of())
            .build();
    openInstead(session);
    return session;
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<StudySession> read(Learner learner, UUID id) {
    return database.selectFrom(SESSIONS).where(isSession(learner, id)).fetchOptional(this::session);
  }

  @Override
  @Transactional
  public Optional<StudySession> fork(Learner learner, UUID id, int afterTurn) {
    learnerLock.hold(learner);
    return locked(isSession(learner, id))
        .map(row -> {
          var forked = session(row);
          var fork = forked.forkedAfter(afterTurn, UUID.randomUUID(), now());
          openInstead(fork);
          copyLog(fork);
          return fork;
        });
  }

  @Override
  @Transactional
  public Optional<StudySession> close(Learner learner, UUID id) {
    var now = now();
    return locked(isSession(learner, id))
        .map(row -> {
          close(row, now);
          return session(row);
        });
  }

  @Override
  @Transactional
  public List<StudySession> takeWithoutEpisode(Learner learner) {
    return take(learner, EPISODE_ATTEMPTS_LEFT.gt(0));
  }

  @Override
  @Transactional
  public List<StudySession> takeWithUntriedEpisode(Learner learner) {
    return take(learner, EPISODE_ATTEMPTS_LEFT.eq(EPISODE_ATTEMPTS));
  }

  @Override
  @Transactional
  public Optional<HeldSession> hold(Learner learner, UUID id, Duration lease) {
    var now = now();
    return locked(isSession(learner, id))
        .map(row -> {
          state(row).requireTurnPossible(now);
          var runId = RunId.random();
          database
              .update(SESSIONS)
              .set(HELD_BY, runId.value())
              .set(HELD_UNTIL, atUtc(now.plus(lease)))
              .where(ID.eq(id.toString()))
              .execute();
          return new HeldSession(session(row), runId, sessionLog.getEventVersion(id.toString()));
        });
  }

  @Override
  @Transactional
  public void store(HeldSession held, @Nullable Summary summary, Turn turn) {
    if (!endHold(held)) {
      throw TurnNotStoredException.holdLost(held);
    }
    var id = held.session().id();
    var events = new ArrayList<SessionEvent>();
    if (summary != null) {
      var log = sessionLog.findEvents(id.toString(), EventFilter.all());
      events.addAll(SummaryEvents.of(logged(held.session()), log, summary));
    }
    events.addAll(TurnEvents.of(id, turn));
    if (!sessionLog.appendEvents(id.toString(), events, held.version())) {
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

  @Override
  @Transactional
  public void deleteAll(Learner learner) {
    learnerLock.hold(learner);
    var now = now();
    var ids =
        database
            .selectFrom(SESSIONS)
            .where(LEARNER.eq(learner.name()))
            .forUpdate()
            .fetch(row -> {
              state(row).requireNotHeld(now);
              return row.get(ID);
            });
    database.deleteFrom(SESSIONS).where(ID.in(ids)).execute();
    ids.forEach(sessionLog::delete);
  }

  private List<StudySession> take(Learner learner, Condition owing) {
    return database
        .update(SESSIONS)
        .set(EPISODE_ATTEMPTS_LEFT, EPISODE_ATTEMPTS_LEFT.minus(1))
        .where(LEARNER.eq(learner.name()))
        .and(owing)
        .returning(ID, LEARNER, OPENED_AT, CLOSED_AT, FORKED_FROM, FORKED_AFTER_TURN)
        .fetch()
        .sortDesc(CLOSED_AT)
        .map(this::session);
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

  private void copyLog(StudySession fork) {
    var events = new ArrayList<SessionEvent>();
    var copied = 0;
    for (var summary : fork.summaries()) {
      events.addAll(turnEvents(fork, copied, summary.lastTurn() + 1));
      events.addAll(SummaryEvents.of(logged(fork), events, summary));
      copied = summary.lastTurn() + 1;
    }
    events.addAll(turnEvents(fork, copied, fork.turns().size()));
    if (!sessionLog.appendEvents(fork.id().toString(), events, EMPTY_LOG)) {
      throw new IllegalStateException("The log of the new session " + fork.id() + " is not empty");
    }
  }

  private static List<SessionEvent> turnEvents(StudySession session, int from, int to) {
    return session.turns().subList(from, to).stream()
        .flatMap(turn -> TurnEvents.of(session.id(), turn).stream())
        .toList();
  }

  private static Session logged(StudySession session) {
    return Session.builder().id(session.id().toString()).createdAt(session.openedAt()).build();
  }

  private void close(Record row, Instant now) {
    if (state(row).needsClosing(now)) {
      row.set(CLOSED_AT, atUtc(now));
      database
          .update(SESSIONS)
          .set(CLOSED_AT, atUtc(now))
          .set(EPISODE_ATTEMPTS_LEFT, session(row).hasTurnsOfItsOwn() ? EPISODE_ATTEMPTS : 0)
          .setNull(HELD_BY)
          .setNull(HELD_UNTIL)
          .where(ID.eq(row.get(ID)))
          .execute();
    }
  }

  private void openInstead(StudySession session) {
    locked(LEARNER.eq(session.learner().name()).and(CLOSED_AT.isNull()))
        .ifPresent(open -> close(open, session.openedAt()));
    sessionLog.saveIfAbsent(logged(session));
    var origin = Optional.ofNullable(session.forkedFrom());
    database
        .insertInto(SESSIONS)
        .set(ID, session.id().toString())
        .set(LEARNER, session.learner().name())
        .set(OPENED_AT, atUtc(session.openedAt()))
        .set(FORKED_FROM, origin.map(from -> from.session().toString()).orElse(null))
        .set(FORKED_AFTER_TURN, origin.map(ForkPoint::turn).orElse(null))
        .execute();
  }

  private Optional<Record> locked(Condition condition) {
    return database.selectFrom(SESSIONS).where(condition).forUpdate().fetchOptional();
  }

  private static Condition isSession(Learner learner, UUID id) {
    return ID.eq(id.toString()).and(LEARNER.eq(learner.name()));
  }

  private static SessionState state(Record row) {
    return new SessionState(
        UUID.fromString(row.get(ID)), instant(row.get(CLOSED_AT)), instant(row.get(HELD_UNTIL)));
  }

  private StudySession session(Record row) {
    var events = sessionLog.findEvents(row.get(ID), EventFilter.all());
    return StudySession.builder()
        .id(UUID.fromString(row.get(ID)))
        .learner(new Learner(row.get(LEARNER)))
        .openedAt(row.get(OPENED_AT).toInstant())
        .closedAt(instant(row.get(CLOSED_AT)))
        .turns(TurnEvents.turns(events))
        .summaries(SummaryEvents.summaries(events))
        .forkedFrom(forkPoint(row))
        .build();
  }

  private static @Nullable ForkPoint forkPoint(Record row) {
    var from = row.get(FORKED_FROM);
    return from == null ? null : new ForkPoint(UUID.fromString(from), row.get(FORKED_AFTER_TURN));
  }

  private Instant now() {
    return clock.instant().truncatedTo(ChronoUnit.MICROS);
  }

  private static OffsetDateTime atUtc(Instant time) {
    return time.atOffset(ZoneOffset.UTC);
  }

  private static @Nullable Instant instant(@Nullable OffsetDateTime time) {
    return time == null ? null : time.toInstant();
  }
}
