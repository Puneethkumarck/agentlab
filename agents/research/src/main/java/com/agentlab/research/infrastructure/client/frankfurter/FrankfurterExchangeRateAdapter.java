package com.agentlab.research.infrastructure.client.frankfurter;

import com.agentlab.research.application.config.ClientProperties;
import com.agentlab.research.domain.exceptions.ExchangeRateNotFoundException;
import com.agentlab.research.domain.exceptions.FrankfurterClientException;
import com.agentlab.research.domain.exceptions.FrankfurterResponseException;
import com.agentlab.research.domain.exceptions.FrankfurterServerException;
import com.agentlab.research.domain.exchange.CurrencyPair;
import com.agentlab.research.domain.exchange.ExchangeRate;
import com.agentlab.research.domain.exchange.ExchangeRateProvider;
import com.agentlab.research.infrastructure.client.frankfurter.mapper.FrankfurterRateMapper;

import lombok.extern.slf4j.Slf4j;

import java.time.Clock;
import java.time.LocalDate;

import org.jspecify.annotations.Nullable;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
@Component
public class FrankfurterExchangeRateAdapter implements ExchangeRateProvider {

  static final String NAME = "frankfurter.dev (European Central Bank)";

  private final RestClient restClient;
  private final FrankfurterRateMapper mapper;
  private final Clock clock;

  public FrankfurterExchangeRateAdapter(
      RestClient.Builder builder,
      ClientProperties properties,
      FrankfurterRateMapper mapper,
      Clock clock) {
    var frankfurter = properties.frankfurter();
    var requestFactory = new SimpleClientHttpRequestFactory();
    requestFactory.setConnectTimeout(frankfurter.connectTimeout());
    requestFactory.setReadTimeout(frankfurter.readTimeout());
    this.restClient =
        builder.clone().baseUrl(frankfurter.url()).requestFactory(requestFactory).build();
    this.mapper = mapper;
    this.clock = clock;
  }

  @Override
  public String name() {
    return NAME;
  }

  @Override
  @Cacheable("exchange-rate")
  @Retryable(
      includes = FrankfurterServerException.class,
      maxRetries = 2,
      delay = 200,
      multiplier = 2,
      maxDelay = 2000,
      jitter = 100)
  public ExchangeRate rate(CurrencyPair pair, @Nullable LocalDate date) {
    var quote = pair.quote().getCurrencyCode();
    var response = fetch(pair, date);
    if (response == null || response.date() == null) {
      throw FrankfurterResponseException.unexpectedResponse(pair, "no rate date");
    }
    var rate = response.rates() == null ? null : response.rates().get(quote);
    if (rate == null) {
      log.info("Frankfurter has no rate pair={}", pair);
      throw ExchangeRateNotFoundException.forPair(pair);
    }
    return mapper.toDomain(pair, rate, response.date(), clock.instant());
  }

  private @Nullable FrankfurterRateResponse fetch(CurrencyPair pair, @Nullable LocalDate date) {
    try {
      return restClient
          .get()
          .uri(uri ->
              uri.path("/{day}")
                  .queryParam("base", pair.base().getCurrencyCode())
                  .queryParam("symbols", pair.quote().getCurrencyCode())
                  .build(date == null ? "latest" : date.toString()))
          .retrieve()
          .body(FrankfurterRateResponse.class);
    } catch (HttpClientErrorException.NotFound exception) {
      log.info("Frankfurter has no rate pair={}", pair);
      throw ExchangeRateNotFoundException.forPair(pair);
    } catch (HttpClientErrorException exception) {
      log.info("Frankfurter rejected pair={} status={}", pair, exception.getStatusCode().value());
      throw FrankfurterClientException.of(pair, exception.getStatusCode().value());
    } catch (HttpServerErrorException | ResourceAccessException exception) {
      log.error("Frankfurter failed pair={}", pair, exception);
      throw FrankfurterServerException.of(pair, exception);
    } catch (RestClientException exception) {
      log.error("Frankfurter sent an unreadable body pair={}", pair, exception);
      throw FrankfurterResponseException.unexpectedResponse(pair, "unreadable body");
    }
  }
}
