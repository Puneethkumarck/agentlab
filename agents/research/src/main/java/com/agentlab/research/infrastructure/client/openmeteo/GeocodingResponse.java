package com.agentlab.research.infrastructure.client.openmeteo;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;

import org.jspecify.annotations.Nullable;

public record GeocodingResponse(@Nullable List<Result> results) {

  public record Result(
      @Nullable String name,
      @Nullable String admin1,
      @Nullable String country,
      @JsonProperty("country_code") @Nullable String countryCode,
      @Nullable BigDecimal latitude,
      @Nullable BigDecimal longitude,
      @Nullable Long population) {}
}
