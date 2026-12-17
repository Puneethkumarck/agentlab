package com.agentlab.research.test.fixtures;

import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.FETCHED_AT;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.research.domain.report.WeatherSource;
import com.agentlab.research.domain.weather.CurrentConditions;
import com.agentlab.research.domain.weather.DailyWeather;
import com.agentlab.research.domain.weather.GeoPlace;

import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@NoArgsConstructor(access = PRIVATE)
public final class WeatherFixtures {

  public static final String OPEN_METEO = "open-meteo.com";
  public static final GeoPlace LISBON =
      new GeoPlace(
          "Lisbon",
          "Lisbon",
          "Portugal",
          "PT",
          new BigDecimal("38.71667"),
          new BigDecimal("-9.13333"),
          517802L);
  public static final GeoPlace PARIS_FRANCE =
      new GeoPlace(
          "Paris",
          "Île-de-France",
          "France",
          "FR",
          new BigDecimal("48.85341"),
          new BigDecimal("2.3488"),
          2138551L);
  public static final GeoPlace PARIS_TEXAS =
      new GeoPlace(
          "Paris",
          "Texas",
          "United States",
          "US",
          new BigDecimal("33.66094"),
          new BigDecimal("-95.55551"),
          24782L);
  public static final CurrentConditions LISBON_NOW =
      new CurrentConditions(
          LocalDateTime.parse("2026-12-17T09:30"),
          "Europe/Lisbon",
          new BigDecimal("14.2"),
          new BigDecimal("0.0"),
          new BigDecimal("11.5"),
          3,
          FETCHED_AT);
  public static final LocalDate DAY = LocalDate.parse("2026-12-20");
  public static final DailyWeather LISBON_DAY =
      new DailyWeather(
          DAY,
          "Europe/Lisbon",
          new BigDecimal("16.1"),
          new BigDecimal("9.4"),
          new BigDecimal("2.3"),
          61,
          FETCHED_AT);
  public static final WeatherSource LISBON_NOW_SOURCE =
      new WeatherSource(OPEN_METEO, LISBON, null, FETCHED_AT);
}
