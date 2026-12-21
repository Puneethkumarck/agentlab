package com.agentlab.platform.model;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.model.AgentModelProperties.Screening;
import com.agentlab.platform.run.ModelPrice;

import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class ScreeningFixtures {

  public static final String HAIKU_ID = "claude-haiku-5-5";
  public static final ModelPrice OPUS = price("4", "20", "0.20", "5");
  public static final ModelPrice SONNET = price("2", "10", "0.10", "2.50");
  public static final ModelPrice HAIKU = price("0.10", "0.50", "0.01", "0.125");

  public static AgentModelProperties screening(
      Map<String, String> ids, @Nullable Integer maxTokens, @Nullable String effort) {
    return new AgentModelProperties(
        "anthropic",
        Map.of("anthropic", "claude-opus-5-5"),
        Map.of("anthropic", "claude-sonnet-5-5"),
        null,
        null,
        null,
        null,
        Map.of("claude-opus-5-5", OPUS, "claude-sonnet-5-5", SONNET, HAIKU_ID, HAIKU),
        new Screening(ids, maxTokens, effort));
  }

  private static ModelPrice price(
      String input, String output, String cacheRead, String cacheWrite) {
    return new ModelPrice(
        new BigDecimal(input),
        new BigDecimal(output),
        new BigDecimal(cacheRead),
        new BigDecimal(cacheWrite));
  }
}
