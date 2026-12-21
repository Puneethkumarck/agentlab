package com.agentlab.newsdesk.application.config;

import com.agentlab.platform.run.RunBudget;

import java.time.Duration;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("newsdesk.variants")
public record VariantProperties(
    @Valid @NotNull Limits baseline, @Valid @NotNull Limits chain, @Valid @NotNull Limits route) {

  public record Limits(
      @Positive int maxSteps,
      @Positive long baseTokens,
      @Positive long tokensPerItem,
      @NotNull @DurationMin(millis = 1) Duration timeout) {

    public RunBudget budget(int items) {
      return new RunBudget(maxSteps, baseTokens + tokensPerItem * items, timeout);
    }
  }
}
