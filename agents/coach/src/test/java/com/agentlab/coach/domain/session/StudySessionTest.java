package com.agentlab.coach.domain.session;

import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static com.agentlab.coach.test.fixtures.SessionFixtures.emptySession;
import static com.agentlab.coach.test.fixtures.SessionFixtures.sessionOfTurns;
import static com.agentlab.coach.test.fixtures.SessionFixtures.summarised;
import static com.agentlab.coach.test.fixtures.SessionFixtures.turn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.coach.domain.exceptions.TurnNotFoundException;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class StudySessionTest {

  private static final UUID FORK = new UUID(0, 2);
  private static final Instant TUESDAY = MONDAY.plus(Duration.ofDays(1));

  @Test
  void shouldNumberTheFirstTurnOne() {
    // when
    var number = emptySession().nextTurnNumber();

    // then
    assertThat(number).isEqualTo(1);
  }

  @Test
  void shouldNumberATurnAfterTheOnesItHolds() {
    // given
    var session =
        emptySession().toBuilder().turns(List.of(turn(1, "wind"), turn(2, "launch"))).build();

    // when
    var number = session.nextTurnNumber();

    // then
    assertThat(number).isEqualTo(3);
  }

  @Test
  void shouldKnowTheConceptsOfAllItsTurns() {
    // given
    var session =
        emptySession().toBuilder()
            .turns(List.of(turn(1, "wind"), turn(2), turn(3, "launch", "wind")))
            .build();

    // when
    var concepts = session.usedConcepts();

    // then
    assertThat(concepts).containsExactlyInAnyOrder("wind", "launch");
  }

  @Test
  void shouldShowEveryTurnWithoutASummary() {
    // given
    var session = sessionOfTurns(3);

    // when
    var shown = session.shownTurns();

    // then
    assertThat(shown).containsExactly(turn(1, "wind"), turn(2, "wind"), turn(3, "wind"));
    assertThat(session.summarisedConcepts()).isEmpty();
  }

  @Test
  void shouldShowTheTurnsAfterItsSummary() {
    // given
    var session = summarised(sessionOfTurns(3), 2);

    // when
    var shown = session.shownTurns();

    // then
    assertThat(shown).containsExactly(turn(3, "wind"));
    assertThat(session.summarisedConcepts()).containsExactly("wind");
    assertThat(session.nextTurnNumber()).isEqualTo(4);
  }

  @Test
  void shouldGiveTheShownTurnsBeforeTheLastOnes() {
    // given
    var session = summarised(sessionOfTurns(5), 1);

    // when
    var older = session.shownBeforeTheLast(2);

    // then
    assertThat(older).containsExactly(turn(2, "wind"), turn(3, "wind"));
  }

  @Test
  void shouldGiveNoTurnBeforeTheLastOnesOfAShortSession() {
    // when
    var older = sessionOfTurns(3).shownBeforeTheLast(4);

    // then
    assertThat(older).isEmpty();
  }

  @Test
  void shouldRefuseASummaryThatLeavesNoTurnToShow() {
    // given
    var session = sessionOfTurns(2);

    // when / then
    assertThatThrownBy(() -> summarised(session, 2)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldForkWithTheTurnsUpToTheNamedOne() {
    // given
    var session = sessionOfTurns(3).toBuilder().closedAt(MONDAY).build();
    var expected =
        sessionOfTurns(2).toBuilder()
            .id(FORK)
            .openedAt(TUESDAY)
            .forkedFrom(new ForkPoint(session.id(), 2))
            .build();

    // when
    var fork = session.forkedAfter(2, FORK, TUESDAY);

    // then
    assertThat(fork).isEqualTo(expected);
  }

  @ParameterizedTest
  @CsvSource({"5, 3", "4, 3", "3, 1", "2, 1", "1, 0"})
  void shouldTakeTheSummariesAlongThatLeaveACopiedTurnToShow(int turn, int summarised) {
    // given
    var session = summarised(summarised(sessionOfTurns(5), 1), 3);

    // when
    var fork = session.forkedAfter(turn, FORK, TUESDAY);

    // then
    assertThat(fork.shownTurns()).hasSize(turn - summarised);
  }

  @ParameterizedTest
  @ValueSource(ints = {-1, 0, 3})
  void shouldNotForkAfterATurnItDoesNotHave(int turn) {
    // given
    var session = sessionOfTurns(2);

    // when / then
    assertThatThrownBy(() -> session.forkedAfter(turn, FORK, TUESDAY))
        .isInstanceOf(TurnNotFoundException.class);
  }

  static Stream<Arguments> sessionsWithAndWithoutTurnsOfTheirOwn() {
    return Stream.of(
        Arguments.of(emptySession(), false),
        Arguments.of(sessionOfTurns(1), true),
        Arguments.of(sessionOfTurns(2).forkedAfter(1, new UUID(0, 2), MONDAY), false),
        Arguments.of(
            sessionOfTurns(2).toBuilder().forkedFrom(new ForkPoint(new UUID(0, 2), 1)).build(),
            true));
  }

  @ParameterizedTest
  @MethodSource("sessionsWithAndWithoutTurnsOfTheirOwn")
  void shouldNotCountCopiedTurnsAsItsOwn(StudySession session, boolean expected) {
    // when
    var own = session.hasTurnsOfItsOwn();

    // then
    assertThat(own).isEqualTo(expected);
  }
}
