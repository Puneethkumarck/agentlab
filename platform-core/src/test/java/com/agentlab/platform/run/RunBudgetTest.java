package com.agentlab.platform.run;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class RunBudgetTest {

  @Test
  void shouldAllowTenStepsSixtyThousandTokensAndTwoMinutesByDefault() {
    // when
    var budget = RunBudget.defaults();

    // then
    assertThat(budget).isEqualTo(new RunBudget(10, 60_000, Duration.ofMinutes(2)));
  }

  @Test
  void shouldRejectZeroSteps() {
    // when/then
    assertThatThrownBy(() -> new RunBudget(0, 60_000, Duration.ofMinutes(2)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("maxSteps must be positive: 0");
  }

  @Test
  void shouldRejectZeroTokens() {
    // when/then
    assertThatThrownBy(() -> new RunBudget(10, 0, Duration.ofMinutes(2)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("tokenBudget must be positive: 0");
  }

  @Test
  void shouldRejectZeroTimeout() {
    // when/then
    assertThatThrownBy(() -> new RunBudget(10, 60_000, Duration.ZERO))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("timeout must be positive: PT0S");
  }
}
