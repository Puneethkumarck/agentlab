package com.agentlab.research.domain.report;

import com.agentlab.research.domain.weather.GeoPlace;

import java.time.Instant;
import java.time.LocalDate;

import org.jspecify.annotations.Nullable;

public record WeatherSource(
    String provider, GeoPlace place, @Nullable LocalDate date, Instant fetchedAt)
    implements Source {}
