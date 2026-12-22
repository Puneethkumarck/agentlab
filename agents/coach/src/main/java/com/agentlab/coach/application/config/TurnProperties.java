package com.agentlab.coach.application.config;

import com.agentlab.platform.run.RunBudget;

import java.time.Duration;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("coach.turn")
public record TurnProperties(
    @NotNull @Valid Prompt prompt, @NotNull Run run, @NotNull Duration leaseMargin) {

  public TurnProperties {
    if (leaseMargin.isNegative()) {
      throw new IllegalArgumentException(
          "coach.turn.lease-margin must not be negative: " + leaseMargin);
    }
  }

  public Duration lease() {
    return run.timeout().plus(leaseMargin);
  }

  public record Prompt(@NotBlank String systemVersion, @NotBlank String turnVersion) {}

  public record Run(int maxSteps, long tokenBudget, Duration timeout) {

    public Run {
      new RunBudget(maxSteps, tokenBudget, timeout);
    }

    public RunBudget budget() {
      return new RunBudget(maxSteps, tokenBudget, timeout);
    }
  }
}
