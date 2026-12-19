package com.agentlab.repodesk.application.config;

import com.agentlab.platform.run.RunBudget;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("repodesk")
public record RepodeskProperties(
    String repository, String oldPlans, Evals evals, Prompt prompt, Tools tools, Run run) {

  public record Evals(String workflow, String job) {}

  public record Prompt(String systemVersion, String questionVersion) {}

  public record Tools(
      int resultMaxChars, int searchPageSize, int listPageSize, int commentPageSize, int logLines) {

    public Tools {
      if (resultMaxChars < 1
          || searchPageSize < 1
          || listPageSize < 1
          || commentPageSize < 1
          || logLines < 1) {
        throw new IllegalArgumentException("The sizes of repodesk.tools must be positive");
      }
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
