package com.agentlab.research.application.config;

import static java.util.Objects.requireNonNull;

import com.agentlab.platform.run.ModelPrice;
import com.agentlab.platform.run.RunBudget;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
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
    Model model,
    Prompt prompt,
    @Valid Tools tools,
    @Nullable Run run,
    @Nullable Loop loop,
    @Nullable Guard guard) {

  public ResearchProperties {
    run = run == null ? Run.DEFAULT : run;
    loop = loop == null ? Loop.FRAMEWORK : loop;
    guard = guard == null ? Guard.DEFAULT : guard;
  }

  public enum Loop {
    FRAMEWORK,
    HAND_WRITTEN
  }

  public record Model(
      String provider,
      Map<String, String> ids,
      Map<String, String> fallbackIds,
      int maxTokens,
      String effort,
      @Nullable Retry retry,
      @Nullable CircuitBreaker circuitBreaker,
      @Nullable Map<String, ModelPrice> prices) {

    public Model {
      retry = retry == null ? Retry.DEFAULT : retry;
      circuitBreaker = circuitBreaker == null ? CircuitBreaker.DEFAULT : circuitBreaker;
      prices = prices == null ? Map.of() : Map.copyOf(prices);
    }

    public Map<String, ModelPrice> selectedPrices() {
      var selected = new LinkedHashMap<String, ModelPrice>();
      for (var id : List.of(pinnedId(), fallbackId())) {
        var price = requireNonNull(prices).get(id);
        if (price == null) {
          throw new IllegalStateException(
              "No price for model %s; set research.model.prices".formatted(id));
        }
        selected.put(id, price);
      }
      return Map.copyOf(selected);
    }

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

    public String fallbackId() {
      var id = fallbackIds.get(providerKey());
      if (id == null) {
        throw new IllegalStateException(
            "No fallback model ID for provider %s; set research.model.fallback-ids.%s"
                .formatted(provider, providerKey()));
      }
      return id;
    }
  }

  public record Retry(int maxRetries, Duration delay, double multiplier, Duration maxDelay) {

    static final Retry DEFAULT = new Retry(3, Duration.ofMillis(500), 2.0, Duration.ofSeconds(5));

    public Retry {
      if (maxRetries < 0 || maxRetries > 3) {
        throw new IllegalArgumentException(
            "research.model.retry.max-retries must be 0 to 3: " + maxRetries);
      }
    }
  }

  public record CircuitBreaker(
      float failureRateThreshold,
      int slidingWindowSize,
      int minimumNumberOfCalls,
      Duration waitDurationInOpenState) {

    static final CircuitBreaker DEFAULT = new CircuitBreaker(50, 10, 5, Duration.ofSeconds(30));
  }

  public record Guard(@Nullable Duration timeout) {

    static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(1);
    static final Guard DEFAULT = new Guard(DEFAULT_TIMEOUT);

    public Guard {
      timeout = timeout == null ? DEFAULT_TIMEOUT : timeout;
      if (timeout.isNegative() || timeout.isZero()) {
        throw new IllegalArgumentException("research.guard.timeout must be positive: " + timeout);
      }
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
