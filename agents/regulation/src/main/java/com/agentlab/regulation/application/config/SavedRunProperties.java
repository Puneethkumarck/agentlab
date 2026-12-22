package com.agentlab.regulation.application.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("regulation.saved-runs")
public record SavedRunProperties(@DefaultValue("2m") Duration leaseMargin) {

  public SavedRunProperties {
    if (leaseMargin.isNegative()) {
      throw new IllegalArgumentException(
          "regulation.saved-runs.lease-margin must not be negative: " + leaseMargin);
    }
  }
}
