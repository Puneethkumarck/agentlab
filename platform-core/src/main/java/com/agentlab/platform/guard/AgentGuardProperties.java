package com.agentlab.platform.guard;

import java.time.Duration;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("agentlab.guard")
public record AgentGuardProperties(@Nullable Duration timeout) {

  static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(1);

  public AgentGuardProperties {
    timeout = timeout == null ? DEFAULT_TIMEOUT : timeout;
    if (timeout.isNegative() || timeout.isZero()) {
      throw new IllegalArgumentException("agentlab.guard.timeout must be positive: " + timeout);
    }
  }
}
