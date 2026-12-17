package com.agentlab.research.domain.exchange;

import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.FIXED_CLOCK;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR_RATE_ON_RATE_DATE;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR_SOURCE;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.PROVIDER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.research.domain.exceptions.UnknownCurrencyException;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ExchangeRateLookupTest {

  @Mock private ExchangeRateProvider provider;

  @Test
  void shouldQuoteLatestRateWithSourceNamingProviderAndFetchTime() {
    // given
    given(provider.name()).willReturn(PROVIDER);
    given(provider.rate(NOK_EUR, null)).willReturn(NOK_EUR_RATE_ON_RATE_DATE);
    var lookup = new ExchangeRateLookup(provider, FIXED_CLOCK);

    // when
    var quote = lookup.quote("NOK", "EUR", null);

    // then
    assertThat(quote).isEqualTo(new RateQuote(NOK_EUR_SOURCE, NOK_EUR_RATE_ON_RATE_DATE));
  }

  @Test
  void shouldConvertAmountAtQuotedRate() {
    // given
    var quote = new RateQuote(NOK_EUR_SOURCE, NOK_EUR_RATE_ON_RATE_DATE);

    // when
    var converted = quote.convert(new BigDecimal("100"));

    // then
    assertThat(converted).isEqualTo(new BigDecimal("8.51"));
  }

  @Test
  void shouldQuoteRateOnRequestedDate() {
    // given
    var date = LocalDate.parse("2026-11-02");
    given(provider.name()).willReturn(PROVIDER);
    given(provider.rate(NOK_EUR, date)).willReturn(NOK_EUR_RATE_ON_RATE_DATE);
    var lookup = new ExchangeRateLookup(provider, FIXED_CLOCK);

    // when
    var quote = lookup.quote("NOK", "EUR", date);

    // then
    assertThat(quote).isEqualTo(new RateQuote(NOK_EUR_SOURCE, NOK_EUR_RATE_ON_RATE_DATE));
  }

  @Test
  void shouldNotFetchWhenCurrencyIsUnknown() {
    // given
    var lookup = new ExchangeRateLookup(provider, FIXED_CLOCK);

    // when/then
    assertThatThrownBy(() -> lookup.quote("NOK", "XBT", null))
        .isInstanceOf(UnknownCurrencyException.class)
        .hasMessage("XBT is not an ISO 4217 currency code");
    then(provider).shouldHaveNoInteractions();
  }
}
