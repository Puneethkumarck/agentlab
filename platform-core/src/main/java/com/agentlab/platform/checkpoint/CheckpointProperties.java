package com.agentlab.platform.checkpoint;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(CheckpointProperties.PREFIX)
public record CheckpointProperties(
    @DefaultValue("false") boolean enabled, @DefaultValue("2m") Duration leaseMargin) {

  static final String PREFIX = "agentlab.checkpoints";

  public CheckpointProperties {
    if (leaseMargin.isNegative()) {
      throw new IllegalArgumentException(
          PREFIX + ".lease-margin must not be negative: " + leaseMargin);
    }
  }
}
