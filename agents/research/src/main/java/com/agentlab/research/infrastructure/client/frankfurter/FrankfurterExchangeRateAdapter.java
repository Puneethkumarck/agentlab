package com.agentlab.research.infrastructure.client.frankfurter;

import com.agentlab.research.application.config.ResearchProperties;
import com.agentlab.research.domain.exchange.CurrencyPair;
import com.agentlab.research.domain.exchange.ExchangeRate;
import com.agentlab.research.domain.exchange.ExchangeRateProvider;
import com.agentlab.research.domain.exchange.ExchangeRateUnavailableException;

import java.time.LocalDate;

import org.jspecify.annotations.Nullable;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class FrankfurterExchangeRateAdapter implements ExchangeRateProvider {

  private final RestClient restClient;

  public FrankfurterExchangeRateAdapter(RestClient.Builder builder, ResearchProperties properties) {
    var frankfurter = properties.frankfurter();
    var requestFactory = new SimpleClientHttpRequestFactory();
    requestFactory.setConnectTimeout(frankfurter.timeout());
    requestFactory.setReadTimeout(frankfurter.timeout());
    this.restClient =
        builder.clone().baseUrl(frankfurter.baseUrl()).requestFactory(requestFactory).build();
  }

  @Override
  public ExchangeRate rate(CurrencyPair pair, @Nullable LocalDate date) {
    var base = pair.base().getCurrencyCode();
    var quote = pair.quote().getCurrencyCode();
    var response =
        restClient
            .get()
            .uri(uri ->
                uri.path("/{day}")
                    .queryParam("base", base)
                    .queryParam("symbols", quote)
                    .build(date == null ? "latest" : date.toString()))
            .retrieve()
            .body(FrankfurterRateResponse.class);
    if (response == null || response.rates() == null || !response.rates().containsKey(quote)) {
      throw new ExchangeRateUnavailableException(pair);
    }
    return new ExchangeRate(pair, response.rates().get(quote), response.date());
  }
}
