package com.agentlab.research.infrastructure.client.frankfurter;

import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR_RATE_ON_RATE_DATE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.research.application.config.ResearchProperties;
import com.agentlab.research.domain.exchange.CurrencyPair;
import com.agentlab.research.domain.exchange.ExchangeRate;
import com.agentlab.research.domain.exchange.ExchangeRateUnavailableException;
import com.agentlab.research.test.stubs.frankfurter.FrankfurterStubs;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class FrankfurterExchangeRateAdapterIntegrationTest {

  private final FrankfurterStubs stubs = new FrankfurterStubs(SharedWireMock.server());
  private final FrankfurterExchangeRateAdapter adapter =
      new FrankfurterExchangeRateAdapter(
          RestClient.builder(),
          new ResearchProperties(
              new ResearchProperties.Model("anthropic", "claude-opus-5-5", 8192, "medium"),
              new ResearchProperties.Prompt("v1", "v1"),
              new ResearchProperties.Frankfurter(
                  SharedWireMock.baseUrl() + FrankfurterStubs.BASE_PATH, Duration.ofSeconds(2))));

  @BeforeEach
  void resetWireMock() {
    SharedWireMock.server().resetAll();
  }

  @Test
  void shouldReadLatestRate() {
    // given
    stubs.stubLatestRate("NOK", "EUR", "2026-12-16", "0.0851");

    // when
    var rate = adapter.rate(NOK_EUR, null);

    // then
    assertThat(rate).isEqualTo(NOK_EUR_RATE_ON_RATE_DATE);
  }

  @Test
  void shouldReadRateOnDate() {
    // given
    stubs.stubRateOn("2026-11-02", "NOK", "EUR", "2026-11-02", "0.0849");

    // when
    var rate = adapter.rate(NOK_EUR, LocalDate.parse("2026-11-02"));

    // then
    assertThat(rate)
        .isEqualTo(
            new ExchangeRate(NOK_EUR, new BigDecimal("0.0849"), LocalDate.parse("2026-11-02")));
  }

  @Test
  void shouldFailWhenQuoteCurrencyIsMissing() {
    // given
    var pair = CurrencyPair.of("NOK", "USD");
    stubs.stubLatestRateWithoutRates("NOK", "USD");

    // when/then
    assertThatThrownBy(() -> adapter.rate(pair, null))
        .isInstanceOf(ExchangeRateUnavailableException.class)
        .hasMessage("No exchange rate for NOK/USD");
  }
}
