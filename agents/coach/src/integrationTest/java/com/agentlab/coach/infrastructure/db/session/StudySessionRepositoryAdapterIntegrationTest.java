package com.agentlab.coach.infrastructure.db.session;

import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static com.agentlab.coach.test.fixtures.SessionFixtures.storeNext;
import static com.agentlab.coach.test.fixtures.SessionFixtures.turn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.coach.CoachIntegrationTest;
import com.agentlab.coach.domain.exceptions.SessionClosedException;
import com.agentlab.coach.domain.exceptions.TurnInProgressException;
import com.agentlab.coach.domain.exceptions.TurnNotStoredException;
import com.agentlab.coach.domain.session.CoachReply;
import com.agentlab.coach.domain.session.ForkPoint;
import com.agentlab.coach.domain.session.HeldSession;
import com.agentlab.coach.domain.session.Learner;
import com.agentlab.coach.domain.session.LearnerMessage;
import com.agentlab.coach.domain.session.StudySession;
import com.agentlab.coach.domain.session.StudySessionRepository;
import com.agentlab.coach.domain.session.Summary;
import com.agentlab.coach.test.config.MovableClockConfiguration;
import com.agentlab.platform.test.clock.MovableClock;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

@Import(MovableClockConfiguration.class)
class StudySessionRepositoryAdapterIntegrationTest extends CoachIntegrationTest {

  private static final Duration LEASE = Duration.ofMinutes(3);

  @Autowired private StudySessionRepository sessions;
  @Autowired private MovableClock clock;
  @Autowired private DSLContext sql;

  private final Learner learner = new Learner("learner-" + UUID.randomUUID());

  @BeforeEach
  void backToMonday() {
    clock.reset();
  }

  @Test
  void shouldReadAnOpenedSession() {
    // given
    var opened = sessions.open(learner);
    var expected =
        StudySession.builder()
            .id(opened.id())
            .learner(learner)
            .openedAt(MONDAY)
            .turns(List.of())
            .summaries(List.of())
            .build();

    // when
    var read = sessions.read(learner, opened.id()).orElseThrow();

    // then
    assertThat(read).isEqualTo(expected).isEqualTo(opened);
  }

  @Test
  void shouldNotLetTheLibraryEndASession() {
    // given
    var opened = sessions.open(learner);

    // when
    var end =
        sql.fetchValue(
            "SELECT expires_at FROM coach.ai_session WHERE id = ?", opened.id().toString());

    // then
    assertThat(end).isNull();
  }

  @Test
  void shouldCloseTheOpenSessionWhenAnotherIsOpened() {
    // given
    var first = sessions.open(learner);
    clock.advance(Duration.ofHours(1));

    // when
    var second = sessions.open(learner);

    // then
    var opened = MONDAY.plus(Duration.ofHours(1));
    assertThat(second).isEqualTo(first.toBuilder().id(second.id()).openedAt(opened).build());
    assertThat(sessions.read(learner, first.id()))
        .contains(first.toBuilder().closedAt(opened).build());
  }

  @Test
  void shouldLeaveNothingOfASessionThatWasNotOpened() {
    // given
    var open = sessions.open(learner);
    sessions.hold(learner, open.id(), LEASE);
    var before = sql.fetchCount(sql.selectFrom("coach.ai_session"));

    // when
    var refused = catchThrowable(() -> sessions.open(learner));

    // then
    assertThat(refused).isInstanceOf(TurnInProgressException.class);
    assertThat(sql.fetchCount(sql.selectFrom("coach.ai_session"))).isEqualTo(before);
    assertThat(sessions.read(learner, open.id())).contains(open);
  }

  @Test
  void shouldLeaveOneSessionOpenOfManyOpenedAtOnce() throws InterruptedException {
    // given
    try (var requests = Executors.newVirtualThreadPerTaskExecutor()) {
      // when
      requests.invokeAll(
          IntStream.range(0, 8)
              .<Callable<StudySession>>mapToObj(request -> () -> sessions.open(learner))
              .toList());
    }

    // then
    var counts =
        sql.fetchOne(
            "SELECT count(*), count(*) FILTER (WHERE closed_at IS NULL) FROM"
                + " coach.learner_session WHERE learner = ?",
            learner.name());
    assertThat(counts.intoList()).containsExactly(8L, 1L);
  }

  @Test
  void shouldGiveASessionThatOwesAnEpisodeThreeTimes() {
    // given
    var session = sessions.open(learner);
    storeNext(sessions, session, null, turn(1));
    var closed = sessions.close(learner, session.id()).orElseThrow();

    // when
    var taken =
        IntStream.range(0, 4).mapToObj(attempt -> sessions.takeWithoutEpisode(learner)).toList();

    // then
    assertThat(taken).containsExactly(List.of(closed), List.of(closed), List.of(closed), List.of());
  }

  @Test
  void shouldGiveASessionWithAnUntriedEpisodeOnce() {
    // given
    var session = sessions.open(learner);
    storeNext(sessions, session, null, turn(1));
    var closed = sessions.close(learner, session.id()).orElseThrow();

    // when
    var taken =
        IntStream.range(0, 2)
            .mapToObj(attempt -> sessions.takeWithUntriedEpisode(learner))
            .toList();

    // then
    assertThat(taken).containsExactly(List.of(closed), List.of());
  }

  @Test
  void shouldGiveTheSessionThatWasClosedLastFirst() {
    // given
    var first = sessions.open(learner);
    storeNext(sessions, first, null, turn(1));
    clock.advance(Duration.ofHours(1));
    var second = sessions.open(learner);
    storeNext(sessions, second, null, turn(1));
    clock.advance(Duration.ofHours(1));
    sessions.open(learner);

    // when
    var taken = sessions.takeWithoutEpisode(learner);

    // then
    assertThat(taken).extracting(StudySession::id).containsExactly(second.id(), first.id());
  }

  @Test
  void shouldOweNoEpisodeWithoutATurnOfItsOwn() {
    // given
    var session = sessions.open(learner);
    storeNext(sessions, session, null, turn(1));
    var fork = sessions.fork(learner, session.id(), 1).orElseThrow();
    sessions.close(learner, fork.id());

    // when
    var taken = sessions.takeWithoutEpisode(learner);

    // then
    assertThat(taken).extracting(StudySession::id).containsExactly(session.id());
  }

  @Test
  void shouldOpenAnotherSessionAfterTheFirstWasClosed() {
    // given
    var first = sessions.open(learner);
    clock.advance(Duration.ofHours(1));
    var closed = sessions.close(learner, first.id()).orElseThrow();

    // when
    var second = sessions.open(learner);

    // then
    assertThat(second.id()).isNotEqualTo(first.id());
    assertThat(closed)
        .isEqualTo(first.toBuilder().closedAt(MONDAY.plus(Duration.ofHours(1))).build());
  }

  @Test
  void shouldKeepTheTimeOfTheFirstClose() {
    // given
    var opened = sessions.open(learner);
    var closed = sessions.close(learner, opened.id()).orElseThrow();
    clock.advance(Duration.ofHours(1));

    // when
    var again = sessions.close(learner, opened.id()).orElseThrow();

    // then
    assertThat(again).isEqualTo(closed);
  }

  @Test
  void shouldNotFindTheSessionOfAnotherLearner() {
    // given
    var id = sessions.open(learner).id();
    var other = new Learner("other");

    // when
    var found =
        Stream.of(
                sessions.read(other, id),
                sessions.close(other, id),
                sessions.fork(other, id, 1),
                sessions.hold(other, id, LEASE))
            .flatMap(Optional::stream);

    // then
    assertThat(found).isEmpty();
  }

  @Test
  void shouldReadTurnsAsTheyWereStored() {
    // given
    var id = sessions.open(learner).id();
    var first =
        turn(1, "wind", "launch").toBuilder()
            .message(new LearnerMessage("What does it say?", "Kites <b>fly</b>.\n\"Really\" 🪁"))
            .build();
    var second = turn(2).toBuilder().reply(CoachReply.outsideTheCourse("how to sail")).build();
    sessions.store(sessions.hold(learner, id, LEASE).orElseThrow(), null, first);
    sessions.store(sessions.hold(learner, id, LEASE).orElseThrow(), null, second);

    // when
    var turns = sessions.read(learner, id).orElseThrow().turns();

    // then
    assertThat(turns).containsExactly(first, second);
  }

  @Test
  void shouldGiveTheHeldSessionWithItsTurns() {
    // given
    var id = sessions.open(learner).id();
    sessions.store(sessions.hold(learner, id, LEASE).orElseThrow(), null, turn(1));

    // when
    var held = sessions.hold(learner, id, LEASE).orElseThrow();

    // then
    assertThat(held)
        .isEqualTo(new HeldSession(sessions.read(learner, id).orElseThrow(), held.runId(), 1));
  }

  @Test
  void shouldRefuseASecondHoldAndACloseWhileARunHoldsTheSession() {
    // given
    var id = sessions.open(learner).id();
    sessions.hold(learner, id, LEASE);

    // when / then
    assertThatThrownBy(() -> sessions.hold(learner, id, LEASE))
        .isInstanceOf(TurnInProgressException.class);
    assertThatThrownBy(() -> sessions.close(learner, id))
        .isInstanceOf(TurnInProgressException.class);
  }

  @Test
  void shouldTakeTheNextTurnAfterARelease() {
    // given
    var id = sessions.open(learner).id();
    var first = sessions.hold(learner, id, LEASE).orElseThrow();
    sessions.release(first);

    // when
    var second = sessions.hold(learner, id, LEASE).orElseThrow();

    // then
    assertThat(second.runId()).isNotEqualTo(first.runId());
  }

  @Test
  void shouldRefuseToHoldAClosedSession() {
    // given
    var id = sessions.open(learner).id();
    sessions.close(learner, id);

    // when / then
    assertThatThrownBy(() -> sessions.hold(learner, id, LEASE))
        .isInstanceOf(SessionClosedException.class);
  }

  @Test
  void shouldTakeOverFromACrashedRunWhenItsLeaseIsOver() {
    // given
    var id = sessions.open(learner).id();
    var crashed = sessions.hold(learner, id, LEASE).orElseThrow();
    clock.advance(LEASE);
    var next = sessions.hold(learner, id, LEASE).orElseThrow();
    sessions.release(crashed);

    // when
    sessions.store(next, null, turn(1));

    // then
    assertThat(sessions.read(learner, id).orElseThrow().turns()).containsExactly(turn(1));
  }

  @Test
  void shouldStoreNothingOfARunThatLostItsHold() {
    // given
    var id = sessions.open(learner).id();
    var late = sessions.hold(learner, id, LEASE).orElseThrow();
    clock.advance(LEASE);
    sessions.hold(learner, id, LEASE);

    // when
    var refused = catchThrowable(() -> sessions.store(late, null, turn(1)));

    // then
    assertThat(refused).isInstanceOf(TurnNotStoredException.class);
    assertThat(sessions.read(learner, id).orElseThrow().turns()).isEmpty();
  }

  @Test
  void shouldKeepTheHoldWhenTheLogChangedMeanwhile() {
    // given
    var id = sessions.open(learner).id();
    var held = sessions.hold(learner, id, LEASE).orElseThrow();
    var stale = new HeldSession(held.session(), held.runId(), held.version() + 1);

    // when / then
    assertThatThrownBy(() -> sessions.store(stale, null, turn(1)))
        .isInstanceOf(TurnNotStoredException.class);
    assertThatThrownBy(() -> sessions.close(learner, id))
        .isInstanceOf(TurnInProgressException.class);
    assertThat(sessions.read(learner, id).orElseThrow().turns()).isEmpty();
  }

  @Test
  void shouldKeepEveryTurnBesideASummary() {
    // given
    var session = sessions.open(learner);
    storeNext(sessions, session, null, turn(1, "wind"));
    storeNext(sessions, session, null, turn(2));
    storeNext(sessions, session, null, turn(3));
    var summary = new Summary("Ada reads the wind.", 1);

    // when
    storeNext(sessions, session, summary, turn(4));

    // then
    assertThat(sessions.read(learner, session.id()))
        .contains(
            session.toBuilder()
                .turns(List.of(turn(1, "wind"), turn(2), turn(3), turn(4)))
                .summaries(List.of(summary))
                .build());
  }

  @Test
  void shouldKeepBothOfTwoSummaries() {
    // given
    var session = sessions.open(learner);
    storeNext(sessions, session, null, turn(1));
    storeNext(sessions, session, null, turn(2));
    var first = new Summary("The first turn.", 1);
    storeNext(sessions, session, first, turn(3));
    storeNext(sessions, session, null, turn(4));
    var second = new Summary("The first three turns.", 3);

    // when
    storeNext(sessions, session, second, turn(5));

    // then
    assertThat(sessions.read(learner, session.id()))
        .contains(
            session.toBuilder()
                .turns(List.of(turn(1), turn(2), turn(3), turn(4), turn(5)))
                .summaries(List.of(first, second))
                .build());
  }

  @Test
  void shouldStoreNoSummaryWithoutItsTurn() {
    // given
    var session = sessions.open(learner);
    storeNext(sessions, session, null, turn(1));
    storeNext(sessions, session, null, turn(2));
    var held = sessions.hold(learner, session.id(), LEASE).orElseThrow();
    var stale = new HeldSession(held.session(), held.runId(), held.version() - 1);

    // when
    var refused = catchThrowable(() -> sessions.store(stale, new Summary("Early.", 1), turn(3)));

    // then
    assertThat(refused).isInstanceOf(TurnNotStoredException.class);
    assertThat(sessions.read(learner, session.id())).contains(held.session());
  }

  @Test
  void shouldForkWithTheSummariesThatCoverOnlyCopiedTurns() {
    // given
    var session = sessions.open(learner);
    var sailing = turn(2).toBuilder().reply(CoachReply.outsideTheCourse("how to sail")).build();
    var first = new Summary("The first turn.", 1);
    var second = new Summary("The first two turns.", 2);
    var third = new Summary("The first four turns.", 4);
    storeNext(sessions, session, null, turn(1, "wind"));
    storeNext(sessions, session, null, sailing);
    storeNext(sessions, session, first, turn(3));
    storeNext(sessions, session, second, turn(4));
    storeNext(sessions, session, null, turn(5));
    storeNext(sessions, session, third, turn(6));
    clock.advance(Duration.ofHours(1));

    // when
    var fork = sessions.fork(learner, session.id(), 4).orElseThrow();

    // then
    var expected =
        StudySession.builder()
            .id(fork.id())
            .learner(learner)
            .openedAt(MONDAY.plus(Duration.ofHours(1)))
            .turns(List.of(turn(1, "wind"), sailing, turn(3), turn(4)))
            .summaries(List.of(first, second))
            .forkedFrom(new ForkPoint(session.id(), 4))
            .build();
    assertThat(fork).isEqualTo(expected);
    assertThat(sessions.read(learner, fork.id())).contains(expected);
    assertThat(sessions.read(learner, session.id()))
        .contains(
            session.toBuilder()
                .closedAt(MONDAY.plus(Duration.ofHours(1)))
                .turns(List.of(turn(1, "wind"), sailing, turn(3), turn(4), turn(5), turn(6)))
                .summaries(List.of(first, second, third))
                .build());
  }

  @Test
  void shouldGoOnWithAClosedSessionWhenNoneIsOpen() {
    // given
    var closed = sessions.open(learner);
    storeNext(sessions, closed, null, turn(1));
    sessions.close(learner, closed.id());
    var fork = sessions.fork(learner, closed.id(), 1).orElseThrow();

    // when
    storeNext(sessions, fork, null, turn(2));

    // then
    assertThat(sessions.read(learner, fork.id()))
        .contains(fork.toBuilder().turns(List.of(turn(1), turn(2))).build());
  }

  @Test
  void shouldNotForkAClosedSessionWhileARunHoldsTheOpenOne() {
    // given
    var closed = sessions.open(learner);
    storeNext(sessions, closed, null, turn(1));
    sessions.close(learner, closed.id());
    var open = sessions.open(learner);
    sessions.hold(learner, open.id(), LEASE);

    // when
    var refused = catchThrowable(() -> sessions.fork(learner, closed.id(), 1));

    // then
    assertThat(refused)
        .isInstanceOf(TurnInProgressException.class)
        .hasMessageContaining(open.id().toString());
  }

  @Test
  void shouldStoreTheNextTurnOfAFork() {
    // given
    var session = sessions.open(learner);
    storeNext(sessions, session, null, turn(1));
    storeNext(sessions, session, null, turn(2));
    var fork = sessions.fork(learner, session.id(), 1).orElseThrow();

    // when
    storeNext(sessions, fork, null, turn(2, "wind"));

    // then
    assertThat(sessions.read(learner, fork.id()).orElseThrow().turns())
        .containsExactly(turn(1), turn(2, "wind"));
    assertThat(sessions.read(learner, session.id()).orElseThrow().turns())
        .containsExactly(turn(1), turn(2));
  }

  @Test
  void shouldCloseTheOpenSessionWhenAnOlderOneIsForked() {
    // given
    var old = sessions.open(learner);
    storeNext(sessions, old, null, turn(1));
    sessions.close(learner, old.id());
    var open = sessions.open(learner);
    clock.advance(Duration.ofHours(1));

    // when
    sessions.fork(learner, old.id(), 1);

    // then
    assertThat(sessions.read(learner, old.id()).orElseThrow().closedAt()).isEqualTo(MONDAY);
    assertThat(sessions.read(learner, open.id()).orElseThrow().closedAt())
        .isEqualTo(MONDAY.plus(Duration.ofHours(1)));
  }

  @Test
  void shouldNotForkWhileARunHoldsTheOpenSession() {
    // given
    var session = sessions.open(learner);
    storeNext(sessions, session, null, turn(1));
    sessions.hold(learner, session.id(), LEASE);
    var before = sql.fetchCount(sql.selectFrom("coach.ai_session"));

    // when / then
    assertThatThrownBy(() -> sessions.fork(learner, session.id(), 1))
        .isInstanceOf(TurnInProgressException.class);
    assertThat(sql.fetchCount(sql.selectFrom("coach.ai_session"))).isEqualTo(before);
  }

  @Test
  void shouldLeaveOneSessionOpenAfterManyForksAtOnce() throws InterruptedException {
    // given
    var session = sessions.open(learner);
    storeNext(sessions, session, null, turn(1));
    try (var requests = Executors.newVirtualThreadPerTaskExecutor()) {
      // when
      requests.invokeAll(
          IntStream.range(0, 8)
              .<Callable<Optional<StudySession>>>mapToObj(
                  request -> () -> sessions.fork(learner, session.id(), 1))
              .toList());
    }

    // then
    assertThat(
            sql.fetchValue(
                "SELECT count(*) FROM coach.learner_session WHERE learner = ?", learner.name()))
        .isEqualTo(9L);
    assertThat(
            sql.fetchValue(
                "SELECT count(*) FROM coach.learner_session WHERE learner = ? AND closed_at IS"
                    + " NULL",
                learner.name()))
        .isEqualTo(1L);
  }

  @RepeatedTest(10)
  void shouldForkOrDeleteButNotFailWhenBothHappenAtOnce() throws InterruptedException {
    // given
    var first = sessions.open(learner);
    storeNext(sessions, first, null, turn(1));
    sessions.fork(learner, first.id(), 1);
    List<Callable<Boolean>> requests =
        List.of(
            () -> sessions.fork(learner, first.id(), 1).isPresent(),
            () -> {
              sessions.deleteAll(learner);
              return true;
            });
    try (var threads = Executors.newVirtualThreadPerTaskExecutor()) {
      // when
      var ended = threads.invokeAll(requests);

      // then
      assertThat(ended).allSatisfy(request -> assertThat(request).succeedsWithin(LEASE));
    }
    assertThat(sessions.read(learner, first.id())).isEmpty();
  }
}
