package com.agentlab.research.infrastructure.client.openmeteo.mapper;

import com.agentlab.research.domain.weather.CurrentConditions;
import com.agentlab.research.domain.weather.DailyWeather;
import com.agentlab.research.domain.weather.GeoPlace;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;

@Mapper
public interface OpenMeteoMapper {

  GeoPlace toPlace(
      String name,
      @Nullable String region,
      @Nullable String country,
      String countryCode,
      BigDecimal latitude,
      BigDecimal longitude,
      @Nullable Long population);

  CurrentConditions toCurrent(
      LocalDateTime time,
      String timezone,
      BigDecimal temperatureC,
      BigDecimal precipitationMm,
      BigDecimal windSpeedKmh,
      int weatherCode,
      Instant fetchedAt);

  DailyWeather toDay(
      LocalDate date,
      String timezone,
      BigDecimal maxTemperatureC,
      BigDecimal minTemperatureC,
      @Nullable BigDecimal precipitationMm,
      int weatherCode,
      Instant fetchedAt);
}
