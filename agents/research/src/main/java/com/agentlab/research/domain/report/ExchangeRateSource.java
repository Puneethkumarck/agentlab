package com.agentlab.research.domain.report;

import com.agentlab.research.domain.exchange.CurrencyPair;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record ExchangeRateSource(
    String provider, CurrencyPair pair, BigDecimal rate, LocalDate rateDate, Instant fetchedAt)
    implements Source {}
