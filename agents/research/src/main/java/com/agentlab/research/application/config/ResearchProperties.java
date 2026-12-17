package com.agentlab.research.application.config;

import com.agentlab.platform.run.RunBudget;

import java.time.Duration;
import java.util.Locale;
import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("research")
public record ResearchProperties(
    Model model, Prompt prompt, @Valid Tools tools, @Nullable Run run, @Nullable Loop loop) {

  public ResearchProperties {
    run = run == null ? Run.DEFAULT : run;
    loop = loop == null ? Loop.FRAMEWORK : loop;
  }

  public enum Loop {
    FRAMEWORK,
    HAND_WRITTEN
  }

  public record Model(String provider, Map<String, String> ids, int maxTokens, String effort) {

    public String providerKey() {
      return provider.trim().toLowerCase(Locale.ROOT);
    }

    public String pinnedId() {
      var id = ids.get(providerKey());
      if (id == null) {
        throw new IllegalStateException(
            "No pinned model ID for provider %s; set research.model.ids.%s"
                .formatted(provider, providerKey()));
      }
      return id;
    }
  }

  public record Prompt(String systemVersion, String questionVersion) {}

  public record Tools(@Positive int wikipediaExtractMaxChars) {}

  public record Run(int maxSteps, long tokenBudget, @Nullable Duration timeout) {

    static final Run DEFAULT =
        new Run(
            RunBudget.DEFAULT_MAX_STEPS, RunBudget.DEFAULT_TOKEN_BUDGET, RunBudget.DEFAULT_TIMEOUT);

    public Run {
      timeout = timeout == null ? RunBudget.DEFAULT_TIMEOUT : timeout;
      new RunBudget(maxSteps, tokenBudget, timeout);
    }

    public RunBudget budget() {
      return new RunBudget(maxSteps, tokenBudget, timeout);
    }
  }
}
