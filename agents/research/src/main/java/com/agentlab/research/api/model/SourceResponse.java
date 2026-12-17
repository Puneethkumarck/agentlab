package com.agentlab.research.api.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record SourceResponse(
    String kind,
    String provider,
    String currencyPair,
    BigDecimal rate,
    LocalDate rateDate,
    Instant fetchedAt) {}
