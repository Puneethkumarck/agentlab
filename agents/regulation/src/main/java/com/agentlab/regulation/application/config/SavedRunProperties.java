package com.agentlab.regulation.application.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("regulation.saved-runs")
public record SavedRunProperties(
    @DefaultValue("30") int keepDays, @DefaultValue("2m") Duration leaseMargin) {

  private static final int MOST_DAYS = 3_650;

  public SavedRunProperties {
    if (keepDays < 1 || keepDays > MOST_DAYS) {
      throw new IllegalArgumentException(
          "regulation.saved-runs.keep-days must be from 1 to " + MOST_DAYS + ": " + keepDays);
    }
    if (leaseMargin.isNegative()) {
      throw new IllegalArgumentException(
          "regulation.saved-runs.lease-margin must not be negative: " + leaseMargin);
    }
  }
}
