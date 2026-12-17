package com.agentlab.research.domain.exchange;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;

public record ExchangeRate(CurrencyPair pair, BigDecimal rate, LocalDate date, Instant fetchedAt) {

  public BigDecimal convert(BigDecimal amount) {
    var minorUnit = Math.max(pair.quote().getDefaultFractionDigits(), 0);
    return amount.multiply(rate).setScale(minorUnit, RoundingMode.HALF_EVEN);
  }
}
