package com.agentlab.coach.domain.session;

import static com.agentlab.coach.test.fixtures.SessionFixtures.emptySession;
import static com.agentlab.coach.test.fixtures.SessionFixtures.turn;
import static org.assertj.core.api.Assertions.assertThat;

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
}
