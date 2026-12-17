package com.agentlab.research.domain.weather;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

public record CurrentConditions(
    LocalDateTime time,
    String timezone,
    BigDecimal temperatureC,
    BigDecimal precipitationMm,
    BigDecimal windSpeedKmh,
    int weatherCode,
    Instant fetchedAt)
    implements WeatherReading {}
