package com.agentlab.research.infrastructure.client.openmeteo;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;

import org.jspecify.annotations.Nullable;

public record WeatherResponse(
    @Nullable String timezone, @Nullable Current current, @Nullable Daily daily) {

  public record Current(
      @Nullable String time,
      @JsonProperty("temperature_2m") @Nullable BigDecimal temperature,
      @Nullable BigDecimal precipitation,
      @JsonProperty("wind_speed_10m") @Nullable BigDecimal windSpeed,
      @JsonProperty("weather_code") @Nullable Integer weatherCode) {}

  public record Daily(
      @Nullable List<String> time,
      @JsonProperty("temperature_2m_max") @Nullable List<@Nullable BigDecimal> maxTemperature,
      @JsonProperty("temperature_2m_min") @Nullable List<@Nullable BigDecimal> minTemperature,
      @JsonProperty("precipitation_sum") @Nullable List<@Nullable BigDecimal> precipitation,
      @JsonProperty("weather_code") @Nullable List<@Nullable Integer> weatherCode) {}
}
