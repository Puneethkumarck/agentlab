package com.agentlab.coach.domain.session;

import static com.agentlab.coach.test.fixtures.SessionFixtures.emptySession;
import static com.agentlab.coach.test.fixtures.SessionFixtures.sessionOfTurns;
import static com.agentlab.coach.test.fixtures.SessionFixtures.summarised;
import static com.agentlab.coach.test.fixtures.SessionFixtures.turn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

class StudySessionTest {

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
}
