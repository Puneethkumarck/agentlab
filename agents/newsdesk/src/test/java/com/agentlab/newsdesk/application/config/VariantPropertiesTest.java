package com.agentlab.newsdesk.application.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunBudget;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class VariantPropertiesTest {

  @Test
  void shouldGrowTheTokenBudgetWithTheItemsOfTheDay() {
    // given
    var limits = new VariantProperties.Limits(2, 40_000, 400, Duration.ofMinutes(4));

    // when
    var budget = limits.budget(14);

    // then
    assertThat(budget).isEqualTo(new RunBudget(2, 45_600, Duration.ofMinutes(4)));
  }

  @Test
  void shouldAllowThreeVotesPerItemTwoLaterStagesAndTheRepairs() {
    // given
    var limits = new VariantProperties.VoteLimits(30, 80_000, 8_000, Duration.ofMinutes(10));

    // when
    var budget = limits.budget(150);

    // then
    assertThat(budget).isEqualTo(new RunBudget(482, 1_280_000, Duration.ofMinutes(10)));
  }
}
