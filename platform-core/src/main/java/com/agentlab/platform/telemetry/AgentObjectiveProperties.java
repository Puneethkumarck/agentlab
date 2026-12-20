package com.agentlab.platform.telemetry;

import java.time.Duration;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("agentlab.objective")
public record AgentObjectiveProperties(@Nullable Double success, @Nullable Duration p95) {

  static final double DEFAULT_SUCCESS = 0.95;
  static final Duration DEFAULT_P95 = Duration.ofMinutes(1);
  static final Duration LONGEST = Duration.ofMinutes(10);

  public AgentObjectiveProperties {
    success = success == null ? DEFAULT_SUCCESS : success;
    p95 = p95 == null ? DEFAULT_P95 : p95;
    if (success <= 0 || success > 1) {
      throw new IllegalArgumentException(
          "agentlab.objective.success must be above 0 and at most 1: " + success);
    }
    if (!p95.isPositive() || p95.compareTo(LONGEST) >= 0) {
      throw new IllegalArgumentException(
          "agentlab.objective.p95 must be positive and below " + LONGEST + ": " + p95);
    }
  }
}
