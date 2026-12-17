package com.agentlab.research.infrastructure.client.frankfurter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import org.jspecify.annotations.Nullable;

public record FrankfurterRateResponse(
    @Nullable BigDecimal amount,
    @Nullable String base,
    @Nullable LocalDate date,
    @Nullable Map<String, BigDecimal> rates) {}
