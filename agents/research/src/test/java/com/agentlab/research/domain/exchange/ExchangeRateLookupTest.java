package com.agentlab.research.domain.exchange;

import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.FIXED_CLOCK;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR_RATE_ON_RATE_DATE;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR_SOURCE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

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
  void shouldQuoteLatestRateWithConvertedAmountAndSource() {
    // given
    given(provider.rate(NOK_EUR, null)).willReturn(NOK_EUR_RATE_ON_RATE_DATE);
    var lookup = new ExchangeRateLookup(provider, FIXED_CLOCK);

    // when
    var quote = lookup.quote("NOK", "EUR", null, new BigDecimal("100"));

    // then
    assertThat(quote).isEqualTo(new RateQuote(NOK_EUR_SOURCE, new BigDecimal("8.51")));
  }

  @Test
  void shouldQuoteRateOnDateWithoutAmount() {
    // given
    var date = LocalDate.parse("2026-11-02");
    given(provider.rate(NOK_EUR, date)).willReturn(NOK_EUR_RATE_ON_RATE_DATE);
    var lookup = new ExchangeRateLookup(provider, FIXED_CLOCK);

    // when
    var quote = lookup.quote("NOK", "EUR", date, null);

    // then
    assertThat(quote).isEqualTo(new RateQuote(NOK_EUR_SOURCE, null));
  }

  @Test
  void shouldNotFetchWhenCurrencyIsUnknown() {
    // given
    var lookup = new ExchangeRateLookup(provider, FIXED_CLOCK);

    // when/then
    assertThatThrownBy(() -> lookup.quote("NOK", "XBT", null, null))
        .isInstanceOf(UnknownCurrencyException.class)
        .hasMessage("XBT is not an ISO 4217 currency code");
    then(provider).shouldHaveNoInteractions();
  }
}
