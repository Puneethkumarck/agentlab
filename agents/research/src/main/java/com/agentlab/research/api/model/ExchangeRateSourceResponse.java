package com.agentlab.research.api.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record ExchangeRateSourceResponse(
    String provider, String currencyPair, BigDecimal rate, LocalDate rateDate, Instant fetchedAt)
    implements SourceResponse {}
