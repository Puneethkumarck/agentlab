package com.agentlab.coach.infrastructure.db.memory;

import static com.agentlab.coach.test.fixtures.MemoryFixtures.newFact;
import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static com.agentlab.coach.test.fixtures.SessionFixtures.storeNext;
import static com.agentlab.coach.test.fixtures.SessionFixtures.turn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;

import com.agentlab.coach.CoachIntegrationTest;
import com.agentlab.coach.application.memory.MemoryHandler;
import com.agentlab.coach.application.session.TurnRecorder;
import com.agentlab.coach.domain.exceptions.TurnInProgressException;
import com.agentlab.coach.domain.exceptions.TurnNotStoredException;
import com.agentlab.coach.domain.memory.Memory;
import com.agentlab.coach.domain.memory.MemoryDecision;
import com.agentlab.coach.domain.memory.MemoryKind;
import com.agentlab.coach.domain.memory.MemoryRepository;
import com.agentlab.coach.domain.session.Learner;
import com.agentlab.coach.domain.session.StudySession;
import com.agentlab.coach.domain.session.StudySessionRepository;
import com.agentlab.coach.domain.turn.TurnRun;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class MemoryRepositoryAdapterIntegrationTest extends CoachIntegrationTest {

  private static final Duration LEASE = Duration.ofMinutes(3);

  @Autowired private MemoryRepository memories;
  @Autowired private StudySessionRepository sessions;
  @Autowired private MemoryHandler handler;
  @Autowired private TurnRecorder recorder;
  @Autowired private DSLContext sql;

  private final Learner learner = new Learner("learner-" + UUID.randomUUID());
  private StudySession session;

  @BeforeEach
  void openASession() {
    session = sessions.open(learner);
  }

  @Test
  void shouldKeepASupersededMemoryWithItsEnd() {
    // given
    var evenings = newFact("Studies in the evenings", "In the evenings.", null);
    var mornings = newFact("Studies in the mornings", "In the mornings.", evenings.id());
    memories.add(session, turn(1), List.of(evenings));
    var newer =
        Memory.builder()
            .id(mornings.id())
            .learner(learner)
            .kind(MemoryKind.FACT)
            .statement("Studies in the mornings")
            .quote("In the mornings.")
            .session(session.id())
            .turn(2)
            .rememberedAt(MONDAY.plusSeconds(120))
            .build();
    var older =
        newer.toBuilder()
            .id(evenings.id())
            .statement("Studies in the evenings")
            .quote("In the evenings.")
            .turn(1)
            .rememberedAt(MONDAY.plusSeconds(60))
            .endedAt(MONDAY.plusSeconds(120))
            .supersededBy(mornings.id())
            .build();

    // when
    memories.add(session, turn(2), List.of(mornings));

    // then
    assertThat(memories.all(learner)).containsExactly(older, newer);
  }

  @Test
  void shouldKeepTheEndOfAMemoryWhoseSuccessorIsDeleted() {
    // given
    var evenings = newFact("Studies in the evenings", "In the evenings.", null);
    var mornings = newFact("Studies in the mornings", "In the mornings.", evenings.id());
    memories.add(session, turn(1), List.of(evenings));
    memories.add(session, turn(2), List.of(mornings));

    // when
    var deleted = memories.delete(learner, mornings.id());

    // then
    assertThat(deleted).isTrue();
    assertThat(memories.all(learner))
        .extracting(Memory::id, Memory::endedAt, Memory::supersededBy)
        .containsExactly(tuple(evenings.id(), MONDAY.plusSeconds(120), null));
  }

  @Test
  void shouldNotDeleteTheMemoryOfAnotherLearner() {
    // given
    var evenings = newFact("Studies in the evenings", "In the evenings.", null);
    memories.add(session, turn(1), List.of(evenings));

    // when
    var deleted = memories.delete(new Learner("someone-else"), evenings.id());

    // then
    assertThat(deleted).isFalse();
    assertThat(memories.all(learner)).hasSize(1);
  }

  @Test
  void shouldStoreNoTurnWithoutItsMemories() {
    // given
    var held = sessions.hold(learner, session.id(), LEASE).orElseThrow();
    var twice = newFact("Studies in the evenings", "In the evenings.", null);
    var decision = new MemoryDecision(List.of(twice, twice), List.of());
    var replied = new TurnRun.Replied(held.runId(), null, turn(1).reply(), decision);

    // when
    var thrown = catchThrowable(() -> recorder.record(held, turn(1).message(), replied));

    // then
    assertThat(thrown).isNotNull();
    assertThat(memories.all(learner)).isEmpty();
    assertThat(sessions.read(learner, session.id()).orElseThrow().turns()).isEmpty();
  }

  @Test
  void shouldStoreNoMemoryWithoutItsTurn() {
    // given
    var held = sessions.hold(learner, session.id(), LEASE).orElseThrow();
    sessions.release(held);
    var evenings = newFact("Studies in the evenings", "In the evenings.", null);
    var decision = new MemoryDecision(List.of(evenings), List.of());
    var replied = new TurnRun.Replied(held.runId(), null, turn(1).reply(), decision);

    // when
    var thrown = catchThrowable(() -> recorder.record(held, turn(1).message(), replied));

    // then
    assertThat(thrown).isInstanceOf(TurnNotStoredException.class);
    assertThat(memories.all(learner)).isEmpty();
  }

  @Test
  void shouldDeleteEverythingOfOneLearner() {
    // given
    var other = new Learner("learner-" + UUID.randomUUID());
    var othersSession = sessions.open(other);
    memories.add(othersSession, turn(1), List.of(newFact("Is a nurse", "A nurse.", null)));
    storeNext(sessions, session, null, turn(1));
    memories.add(session, turn(1), List.of(newFact("Is a pilot", "A pilot.", null)));
    var fork = sessions.fork(learner, session.id(), 1).orElseThrow();

    // when
    handler.deleteEverything(learner);

    // then
    assertThat(sessions.read(learner, session.id())).isEmpty();
    assertThat(sessions.read(learner, fork.id())).isEmpty();
    assertThat(memories.all(learner)).isEmpty();
    assertThat(
            sql.fetchCount(
                sql.selectFrom("coach.ai_session")
                    .where("id IN (?, ?)", session.id().toString(), fork.id().toString())))
        .isZero();
    assertThat(sessions.read(other, othersSession.id())).isPresent();
    assertThat(memories.all(other)).hasSize(1);
  }

  @Test
  void shouldDeleteNothingWhileATurnRuns() {
    // given
    memories.add(session, turn(1), List.of(newFact("Is a pilot", "A pilot.", null)));
    sessions.hold(learner, session.id(), LEASE);

    // when
    var thrown = catchThrowable(() -> handler.deleteEverything(learner));

    // then
    assertThat(thrown).isInstanceOf(TurnInProgressException.class);
    assertThat(sessions.read(learner, session.id())).isPresent();
    assertThat(memories.all(learner)).hasSize(1);
  }
}
