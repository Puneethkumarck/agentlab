package com.agentlab.research.infrastructure.client.frankfurter;

import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.FETCHED_AT;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR_RATE_ON_RATE_DATE;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.research.application.config.ClientProperties;
import com.agentlab.research.domain.exceptions.ExchangeRateNotFoundException;
import com.agentlab.research.domain.exceptions.FrankfurterClientException;
import com.agentlab.research.domain.exceptions.FrankfurterResponseException;
import com.agentlab.research.domain.exceptions.FrankfurterServerException;
import com.agentlab.research.domain.exchange.CurrencyPair;
import com.agentlab.research.domain.exchange.ExchangeRate;
import com.agentlab.research.domain.exchange.ExchangeRateProvider;
import com.agentlab.research.infrastructure.client.frankfurter.mapper.FrankfurterRateMapperImpl;
import com.agentlab.research.infrastructure.config.ResilienceConfiguration;
import com.agentlab.research.test.config.FixedClockConfiguration;
import com.agentlab.research.test.stubs.frankfurter.FrankfurterStubs;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

@SpringBootTest(
    classes = {
      FrankfurterExchangeRateAdapter.class,
      FrankfurterRateMapperImpl.class,
      ResilienceConfiguration.class,
      FixedClockConfiguration.class,
      FrankfurterExchangeRateAdapterIntegrationTest.Wiring.class
    })
class FrankfurterExchangeRateAdapterIntegrationTest {

  private final FrankfurterStubs stubs = new FrankfurterStubs(SharedWireMock.server());

  @Autowired private ExchangeRateProvider adapter;

  @DynamicPropertySource
  static void frankfurter(DynamicPropertyRegistry registry) {
    registry.add(
        "application.clients.frankfurter.url",
        () -> SharedWireMock.baseUrl() + FrankfurterStubs.BASE_PATH);
    registry.add("application.clients.frankfurter.connect-timeout", () -> "2s");
    registry.add("application.clients.frankfurter.read-timeout", () -> "1s");
  }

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
            new ExchangeRate(
                NOK_EUR, new BigDecimal("0.0849"), LocalDate.parse("2026-11-02"), FETCHED_AT));
  }

  @Test
  void shouldNotFindRateWhenQuoteCurrencyIsMissing() {
    // given
    stubs.stubLatestRateWithoutRates("NOK", "USD");

    // when/then
    assertThatThrownBy(() -> adapter.rate(CurrencyPair.of("NOK", "USD"), null))
        .isInstanceOf(ExchangeRateNotFoundException.class)
        .hasMessage("No exchange rate for NOK/USD");
  }

  @Test
  void shouldNotFindRateWhenServiceAnswersNotFound() {
    // given
    stubs.stubLatest("NOK", "EUR", aResponse().withStatus(404));

    // when/then
    assertThatThrownBy(() -> adapter.rate(NOK_EUR, null))
        .isInstanceOf(ExchangeRateNotFoundException.class)
        .hasMessage("No exchange rate for NOK/EUR");
  }

  @Test
  void shouldRejectWithoutRetryWhenServiceAnswersOtherClientError() {
    // given
    stubs.stubLatest("NOK", "EUR", aResponse().withStatus(422).withBody("secret detail"));

    // when/then
    assertThatThrownBy(() -> adapter.rate(NOK_EUR, null))
        .isInstanceOf(FrankfurterClientException.class)
        .hasMessage("The exchange-rate service rejected the request for NOK/EUR with status 422");
    assertThat(stubs.latestRequestCount()).isEqualTo(1);
  }

  @Test
  void shouldRetryServerErrorAndReturnRate() {
    // given
    stubs.stubLatestFailingOnceThenRate("NOK", "EUR", 503, "2026-12-16", "0.0851");

    // when
    var rate = adapter.rate(NOK_EUR, null);

    // then
    assertThat(rate).isEqualTo(NOK_EUR_RATE_ON_RATE_DATE);
    assertThat(stubs.latestRequestCount()).isEqualTo(2);
  }

  @Test
  void shouldFailAfterThreeAttemptsWhenServerKeepsFailing() {
    // given
    stubs.stubLatest("NOK", "EUR", aResponse().withStatus(500));

    // when/then
    assertThatThrownBy(() -> adapter.rate(NOK_EUR, null))
        .isInstanceOf(FrankfurterServerException.class)
        .hasMessage("The exchange-rate service is unavailable for NOK/EUR");
    assertThat(stubs.latestRequestCount()).isEqualTo(3);
  }

  @Test
  void shouldTreatReadTimeoutAsServerFailure() {
    // given
    stubs.stubLatest(
        "NOK",
        "EUR",
        okJson("{\"date\":\"2026-12-16\",\"rates\":{\"EUR\":0.0851}}").withFixedDelay(1500));

    // when/then
    assertThatThrownBy(() -> adapter.rate(NOK_EUR, null))
        .isInstanceOf(FrankfurterServerException.class);
  }

  @Test
  void shouldRejectResponseWithoutRateDate() {
    // given
    stubs.stubLatest("NOK", "EUR", okJson("{\"base\":\"NOK\",\"rates\":{\"EUR\":0.0851}}"));

    // when/then
    assertThatThrownBy(() -> adapter.rate(NOK_EUR, null))
        .isInstanceOf(FrankfurterResponseException.class)
        .hasMessage(
            "The exchange-rate service sent an unusable response for NOK/EUR: no rate date");
  }

  @Test
  void shouldRejectUnreadableBody() {
    // given
    stubs.stubLatest("NOK", "EUR", okJson("{not json"));

    // when/then
    assertThatThrownBy(() -> adapter.rate(NOK_EUR, null))
        .isInstanceOf(FrankfurterResponseException.class)
        .hasMessage(
            "The exchange-rate service sent an unusable response for NOK/EUR: unreadable body");
  }

  @TestConfiguration(proxyBeanMethods = false)
  @EnableConfigurationProperties(ClientProperties.class)
  static class Wiring {

    @Bean
    RestClient.Builder restClientBuilder() {
      return RestClient.builder();
    }
  }
}
