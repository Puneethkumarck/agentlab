package com.agentlab.research.domain.exchange;

import java.time.LocalDate;

import org.jspecify.annotations.Nullable;

public interface ExchangeRateProvider {

  ExchangeRate rate(CurrencyPair pair, @Nullable LocalDate date);
}
