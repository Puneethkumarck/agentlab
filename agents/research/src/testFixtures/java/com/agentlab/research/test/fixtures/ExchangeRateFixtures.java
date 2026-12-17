package com.agentlab.research.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.RunId;
import com.agentlab.research.domain.exchange.CurrencyPair;
import com.agentlab.research.domain.exchange.ExchangeRate;
import com.agentlab.research.domain.report.Citation;
import com.agentlab.research.domain.report.ExchangeRateSource;
import com.agentlab.research.domain.report.ResearchReport;
import com.agentlab.research.domain.research.ResearchRun;

import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

@NoArgsConstructor(access = PRIVATE)
public final class ExchangeRateFixtures {

  public static final Instant FETCHED_AT = Instant.parse("2026-12-17T09:30:00Z");
  public static final Clock FIXED_CLOCK = Clock.fixed(FETCHED_AT, ZoneOffset.UTC);
  public static final CurrencyPair NOK_EUR = CurrencyPair.of("NOK", "EUR");
  public static final LocalDate RATE_DATE = LocalDate.parse("2026-12-16");
  public static final BigDecimal NOK_EUR_RATE = new BigDecimal("0.0851");
  public static final ExchangeRate NOK_EUR_RATE_ON_RATE_DATE =
      new ExchangeRate(NOK_EUR, NOK_EUR_RATE, RATE_DATE, FETCHED_AT);
  public static final String PROVIDER = "frankfurter.dev (European Central Bank)";
  public static final ExchangeRateSource NOK_EUR_SOURCE =
      new ExchangeRateSource(PROVIDER, NOK_EUR, NOK_EUR_RATE, RATE_DATE, FETCHED_AT);

  public static ResearchRun answeredWithRate(RunId runId) {
    return new ResearchRun.Answered(
        runId,
        new ResearchReport(
            "100 NOK is 8.51 EUR.", List.of(new Citation(0)), List.of(NOK_EUR_SOURCE)));
  }
}
