package com.agentlab.research.domain.exchange;

import com.agentlab.research.domain.report.ExchangeRateSource;

import java.math.BigDecimal;

import org.jspecify.annotations.Nullable;

public record RateQuote(ExchangeRateSource source, @Nullable BigDecimal converted) {}
