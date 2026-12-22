package com.agentlab.regulation.application.config;

import com.agentlab.platform.run.RunBudget;
import com.agentlab.regulation.domain.answer.LookupSizes;

import java.time.Duration;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("regulation")
public record AnswerProperties(
    @NotNull @Valid Prompt prompt, @NotNull Tools tools, @NotNull Run run) {

  public record Prompt(@NotBlank String systemVersion, @NotBlank String questionVersion) {}

  public record Tools(int resultMaxChars, int searchResults, int shortenedChars) {

    public Tools {
      new LookupSizes(resultMaxChars, searchResults, shortenedChars);
    }

    public LookupSizes sizes() {
      return new LookupSizes(resultMaxChars, searchResults, shortenedChars);
    }
  }

  public record Run(int maxSteps, long tokenBudget, Duration timeout) {

    public Run {
      new RunBudget(maxSteps, tokenBudget, timeout);
    }

    public RunBudget budget() {
      return new RunBudget(maxSteps, tokenBudget, timeout);
    }
  }
}
