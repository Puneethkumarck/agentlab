package com.agentlab.research.domain.exchange;

import com.agentlab.research.domain.report.ExchangeRateSource;

import java.math.BigDecimal;

public record RateQuote(ExchangeRateSource source, ExchangeRate rate) {

  public BigDecimal convert(BigDecimal amount) {
    return rate.convert(amount);
  }
}
