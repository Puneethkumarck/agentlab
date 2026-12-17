package com.agentlab.research.api.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.jspecify.annotations.Nullable;

public record WeatherSourceResponse(
    String provider,
    String place,
    @Nullable String country,
    BigDecimal latitude,
    BigDecimal longitude,
    @Nullable LocalDate date,
    Instant fetchedAt)
    implements SourceResponse {}
