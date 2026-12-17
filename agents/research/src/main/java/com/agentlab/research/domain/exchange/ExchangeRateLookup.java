package com.agentlab.research.domain.exchange;

import com.agentlab.research.domain.report.ExchangeRateSource;

import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.LocalDate;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ExchangeRateLookup {

  private final ExchangeRateProvider provider;
  private final Clock clock;

  public RateQuote quote(String from, String to, @Nullable LocalDate date) {
    var pair = CurrencyPair.of(from, to);
    var rate = provider.rate(pair, date);
    var source =
        new ExchangeRateSource(provider.name(), pair, rate.rate(), rate.date(), clock.instant());
    return new RateQuote(source, rate);
  }
}
