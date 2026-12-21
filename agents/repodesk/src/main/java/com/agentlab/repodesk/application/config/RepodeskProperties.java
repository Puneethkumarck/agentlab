package com.agentlab.repodesk.application.config;

import com.agentlab.platform.run.RunBudget;

import java.math.BigDecimal;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("repodesk")
public record RepodeskProperties(
    String repository,
    String oldPlans,
    Evals evals,
    Prompt prompt,
    ThreadSize thread,
    Tools tools,
    Run run,
    Screening screening,
    Offer offer,
    Spending spending,
    Feedback feedback) {

  public record Evals(String workflow, String job) {}

  public record Prompt(
      String systemVersion,
      String questionVersion,
      String threadVersion,
      String finishVersion,
      String screeningVersion) {}

  public record Screening(String model, BigDecimal inputPrice) {}

  public record Spending(BigDecimal dailyCap) {

    public Spending {
      if (dailyCap.signum() <= 0) {
        throw new IllegalArgumentException("repodesk.spending.daily-cap must be positive");
      }
    }
  }

  public record Feedback(String grafanaUrl) {}

  public record Offer(Duration lifetime) {

    public Offer {
      if (!lifetime.isPositive()) {
        throw new IllegalArgumentException("repodesk.offer.lifetime must be positive");
      }
    }
  }

  public record ThreadSize(int maxChars) {

    private static final int SMALLEST = 1_000;

    public ThreadSize {
      if (maxChars < SMALLEST) {
        throw new IllegalArgumentException(
            "repodesk.thread.max-chars must be at least " + SMALLEST);
      }
    }
  }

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
