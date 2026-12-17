package com.agentlab.research.domain.weather;

import java.math.BigDecimal;

import org.jspecify.annotations.Nullable;

public record GeoPlace(
    String name,
    @Nullable String region,
    @Nullable String country,
    String countryCode,
    BigDecimal latitude,
    BigDecimal longitude,
    @Nullable Long population) {

  public String label() {
    return region == null || region.isBlank()
        ? "%s, %s".formatted(name, countryCode)
        : "%s, %s, %s".formatted(name, region, countryCode);
  }
}
