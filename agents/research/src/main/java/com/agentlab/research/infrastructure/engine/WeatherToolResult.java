package com.agentlab.research.infrastructure.engine;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.jspecify.annotations.Nullable;

public record WeatherToolResult(
    int source,
    String place,
    BigDecimal latitude,
    BigDecimal longitude,
    String timezone,
    @Nullable LocalDateTime time,
    @Nullable LocalDate date,
    @Nullable BigDecimal temperatureC,
    @Nullable BigDecimal maxTemperatureC,
    @Nullable BigDecimal minTemperatureC,
    BigDecimal precipitationMm,
    @Nullable BigDecimal windSpeedKmh,
    int weatherCode) {}
