package com.agentlab.platform.run;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

class RunOutcomeTest {

  @Test
  void shouldNameEachOutcomeAsItAppearsOnTheWire() {
    // when
    var names = Arrays.stream(RunOutcome.values()).map(RunOutcome::name).toList();

    // then
    assertThat(names)
        .containsExactly(
            "ANSWERED",
            "NOT_FOUND",
            "INVALID_ANSWER",
            "STEP_LIMIT",
            "BUDGET_EXHAUSTED",
            "TIMEOUT",
            "STAGNATED",
            "GUARD_TRIPPED",
            "MODEL_REFUSED");
  }
}
