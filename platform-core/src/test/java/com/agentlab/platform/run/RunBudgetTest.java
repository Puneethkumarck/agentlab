package com.agentlab.platform.run;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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

  @ParameterizedTest
  @CsvSource({
    "0, 0, 0, false",
    "0, 399999, 119, false",
    "12, 299999, 89, false",
    "13, 0, 0, true",
    "15, 0, 0, true",
    "1, 300000, 0, true",
    "1, 0, 90, true"
  })
  void shouldSayWhetherLittleIsLeft(int steps, long tokens, long seconds, boolean expected) {
    // given
    var budget = new RunBudget(16, 400_000, Duration.ofMinutes(2));

    // when
    var nearlyUsed = budget.nearlyUsed(new RunUsage(steps, tokens, Duration.ofSeconds(seconds)));

    // then
    assertThat(nearlyUsed).isEqualTo(expected);
  }
}
