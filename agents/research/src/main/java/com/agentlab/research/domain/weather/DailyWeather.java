package com.agentlab.research.domain.weather;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record DailyWeather(
    LocalDate date,
    String timezone,
    BigDecimal maxTemperatureC,
    BigDecimal minTemperatureC,
    BigDecimal precipitationMm,
    int weatherCode,
    Instant fetchedAt)
    implements WeatherReading {}
