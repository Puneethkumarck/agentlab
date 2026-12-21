package com.agentlab.newsdesk.application.config;

import com.agentlab.newsdesk.domain.digest.Votes;
import com.agentlab.platform.run.RunBudget;

import java.time.Duration;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("newsdesk.variants")
public record VariantProperties(
    @Valid @NotNull Limits baseline,
    @Valid @NotNull Limits chain,
    @Valid @NotNull Limits route,
    @Valid @NotNull VoteLimits parallel,
    @Valid @NotNull Limits orchestratorWorkers,
    @Valid @NotNull EditorLimits evaluatorOptimizer) {

  public record Limits(
      @Positive int maxSteps,
      @Positive long baseTokens,
      @Positive long tokensPerItem,
      @NotNull @DurationMin(millis = 1) Duration timeout) {

    public RunBudget budget(int items) {
      return new RunBudget(maxSteps, baseTokens + tokensPerItem * items, timeout);
    }
  }

  public record EditorLimits(
      @Positive int maxSteps,
      @Positive long baseTokens,
      @Positive long tokensPerItem,
      @NotNull @DurationMin(millis = 1) Duration timeout,
      @Min(1) @Max(10) int passMark) {

    public RunBudget budget(int items) {
      return new RunBudget(maxSteps, baseTokens + tokensPerItem * items, timeout);
    }
  }

  public record VoteLimits(
      @PositiveOrZero int repairCalls,
      @Positive long baseTokens,
      @Positive long tokensPerItem,
      @NotNull @DurationMin(millis = 1) Duration timeout) {

    private static final int LATER_STAGES = 2;

    public RunBudget budget(int items) {
      return new RunBudget(
          Votes.PER_ITEM * items + LATER_STAGES + repairCalls,
          baseTokens + tokensPerItem * items,
          timeout);
    }
  }
}
