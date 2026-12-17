package com.agentlab.research.infrastructure.engine;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.jspecify.annotations.Nullable;

public record ExchangeRateToolResult(
    int source,
    String pair,
    BigDecimal rate,
    LocalDate rateDate,
    @Nullable BigDecimal amount,
    @Nullable BigDecimal converted) {}
