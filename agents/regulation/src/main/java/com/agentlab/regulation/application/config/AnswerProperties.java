package com.agentlab.regulation.application.config;

import com.agentlab.platform.run.RunBudget;

import java.time.Duration;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("regulation")
public record AnswerProperties(Prompt prompt, @Valid Tools tools, Run run) {

  public record Prompt(String systemVersion, String questionVersion) {}

  public record Tools(
      @Positive int resultMaxChars, @Positive int searchResults, @Positive int shortenedChars) {}

  public record Run(int maxSteps, long tokenBudget, Duration timeout) {

    public Run {
      new RunBudget(maxSteps, tokenBudget, timeout);
    }

    public RunBudget budget() {
      return new RunBudget(maxSteps, tokenBudget, timeout);
    }
  }
}
