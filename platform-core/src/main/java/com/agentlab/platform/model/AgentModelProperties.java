package com.agentlab.platform.model;

import static java.util.Objects.requireNonNull;

import com.agentlab.platform.run.ModelPrice;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(AgentModelProperties.PREFIX)
public record AgentModelProperties(
    String provider,
    Map<String, String> ids,
    Map<String, String> fallbackIds,
    @Nullable Integer maxTokens,
    @Nullable String effort,
    @Nullable Retry retry,
    @Nullable CircuitBreaker circuitBreaker,
    @Nullable Map<String, ModelPrice> prices,
    @Nullable Screening screening) {

  static final String PREFIX = "agentlab.model";
  static final int DEFAULT_MAX_TOKENS = 8192;
  static final String DEFAULT_EFFORT = "medium";

  public AgentModelProperties {
    ids = ids == null ? Map.of() : Map.copyOf(ids);
    fallbackIds = fallbackIds == null ? Map.of() : Map.copyOf(fallbackIds);
    maxTokens = maxTokens == null ? DEFAULT_MAX_TOKENS : maxTokens;
    effort = effort == null ? DEFAULT_EFFORT : effort;
    retry = retry == null ? Retry.DEFAULT : retry;
    circuitBreaker = circuitBreaker == null ? CircuitBreaker.DEFAULT : circuitBreaker;
    prices = prices == null ? Map.of() : Map.copyOf(prices);
  }

  public Map<String, ModelPrice> selectedPrices() {
    var selected = new LinkedHashMap<String, ModelPrice>();
    var ids = new ArrayList<>(List.of(pinnedId(), fallbackId()));
    screeningModel().map(ScreeningModel::id).ifPresent(ids::add);
    for (var id : ids) {
      var price = requireNonNull(prices).get(id);
      if (price == null) {
        throw new IllegalStateException(
            "No price for model %s; set %s.prices".formatted(id, PREFIX));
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
          "No pinned model ID for provider %s; set %s.ids.%s"
              .formatted(provider.trim(), PREFIX, providerKey()));
    }
    return id;
  }

  public String fallbackId() {
    var id = fallbackIds.get(providerKey());
    if (id == null) {
      throw new IllegalStateException(
          "No fallback model ID for provider %s; set %s.fallback-ids.%s"
              .formatted(provider.trim(), PREFIX, providerKey()));
    }
    return id;
  }

  public Optional<ScreeningModel> screeningModel() {
    if (screening == null) {
      return Optional.empty();
    }
    var id = screening.ids().get(providerKey());
    if (id == null) {
      throw new IllegalStateException(
          "No screening model ID for provider %s; set %s.screening.ids.%s"
              .formatted(provider.trim(), PREFIX, providerKey()));
    }
    return Optional.of(
        new ScreeningModel(
            id, requireNonNull(screening.maxTokens()), requireNonNull(screening.effort())));
  }

  public record Screening(
      Map<String, String> ids, @Nullable Integer maxTokens, @Nullable String effort) {

    static final String DEFAULT_EFFORT = "low";

    public Screening {
      ids = ids == null ? Map.of() : Map.copyOf(ids);
      if (maxTokens == null || maxTokens <= 0) {
        throw new IllegalArgumentException(
            PREFIX + ".screening.max-tokens must be set and above 0: " + maxTokens);
      }
      effort = effort == null ? DEFAULT_EFFORT : effort;
    }
  }

  public record Retry(int maxRetries, Duration delay, double multiplier, Duration maxDelay) {

    static final Retry DEFAULT = new Retry(3, Duration.ofMillis(500), 2.0, Duration.ofSeconds(5));

    public Retry {
      if (maxRetries < 0 || maxRetries > 3) {
        throw new IllegalArgumentException(
            PREFIX + ".retry.max-retries must be 0 to 3: " + maxRetries);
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
}
