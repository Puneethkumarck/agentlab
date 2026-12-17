package com.agentlab.research.application.config;

import com.agentlab.platform.run.RunBudget;

import java.time.Duration;
import java.util.Locale;
import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("research")
public record ResearchProperties(Model model, Prompt prompt, @Valid Tools tools, Run run) {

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

  public record Run(int maxSteps, long tokenBudget, Duration timeout) {

    public Run {
      new RunBudget(maxSteps, tokenBudget, timeout);
    }

    public RunBudget budget() {
      return new RunBudget(maxSteps, tokenBudget, timeout);
    }
  }
}
