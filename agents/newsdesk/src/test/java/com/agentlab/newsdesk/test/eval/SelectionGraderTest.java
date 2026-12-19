package com.agentlab.newsdesk.test.eval;

import static com.agentlab.newsdesk.test.fixtures.EvalFixtures.DAY;
import static com.agentlab.newsdesk.test.fixtures.EvalFixtures.NOTHING_FOUND;
import static com.agentlab.newsdesk.test.fixtures.EvalFixtures.citing;
import static com.agentlab.newsdesk.test.fixtures.EvalFixtures.labelled;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

class SelectionGraderTest {

  private static final SelectionGrader FOUR_OF_SIX_IN_SCOPE =
      new SelectionGrader(labelled("y market", "y market", "y market", "y none", "n", "n"));

  @Test
  void shouldPassADigestAtTheBar() {
    // when
    var failure = FOUR_OF_SIX_IN_SCOPE.failure(DAY, citing(1, 2, 3, 4, 5));

    // then
    assertThat(failure).isEmpty();
  }

  @Test
  void shouldFailADigestBelowTheBarNamingTheItemsOutOfScope() {
    // when
    var failure = FOUR_OF_SIX_IN_SCOPE.failure(DAY, citing(1, 2, 5, 6));

    // then
    assertThat(failure)
        .contains("selection: precision 0.50 is below 0.80, out of scope: items 5, 6");
  }

  @Test
  void shouldMeasurePrecisionAndRecall() {
    // when
    var metrics = FOUR_OF_SIX_IN_SCOPE.metrics(DAY, citing(1, 5));

    // then
    assertThat(metrics)
        .isEqualTo(Map.of(SelectionGrader.PRECISION, 0.5, SelectionGrader.RECALL, 0.25));
  }

  @Test
  void shouldPassAPreciseDigestWhateverItsRecall() {
    // when
    var failure = FOUR_OF_SIX_IN_SCOPE.failure(DAY, citing(1));

    // then
    assertThat(failure).isEmpty();
  }

  @Test
  void shouldGiveRecallZeroAndNoPrecisionWhenNothingWasCited() {
    // when
    var metrics = FOUR_OF_SIX_IN_SCOPE.metrics(DAY, NOTHING_FOUND);

    // then
    assertThat(metrics).isEqualTo(Map.of(SelectionGrader.RECALL, 0.0));
  }

  @Test
  void shouldGiveNoRecallOnADayWithNothingInScope() {
    // when
    var metrics = new SelectionGrader(labelled("n", "n")).metrics(DAY, citing(1));

    // then
    assertThat(metrics).isEqualTo(Map.of(SelectionGrader.PRECISION, 0.0));
  }
}
