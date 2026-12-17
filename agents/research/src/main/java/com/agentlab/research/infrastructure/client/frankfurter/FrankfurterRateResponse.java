package com.agentlab.research.infrastructure.client.frankfurter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

record FrankfurterRateResponse(
    BigDecimal amount, String base, LocalDate date, Map<String, BigDecimal> rates) {}
