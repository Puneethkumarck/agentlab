package com.agentlab.research.infrastructure.client.openmeteo;

import com.agentlab.research.application.config.ClientProperties;
import com.agentlab.research.domain.exceptions.OpenMeteoClientException;
import com.agentlab.research.domain.exceptions.OpenMeteoResponseException;
import com.agentlab.research.domain.exceptions.OpenMeteoServerException;
import com.agentlab.research.domain.weather.CurrentConditions;
import com.agentlab.research.domain.weather.DailyWeather;
import com.agentlab.research.domain.weather.GeoPlace;
import com.agentlab.research.domain.weather.WeatherProvider;
import com.agentlab.research.infrastructure.client.openmeteo.mapper.OpenMeteoMapper;

import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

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
import org.springframework.web.util.UriBuilder;

@Slf4j
@Component
public class OpenMeteoAdapter implements WeatherProvider {

  static final String NAME = "open-meteo.com";
  private static final String GEOCODING = "geocoding";
  private static final String CURRENT = "current";
  private static final String FORECAST = "forecast";
  private static final String ARCHIVE = "archive";
  private static final String CURRENT_FIELDS =
      "temperature_2m,precipitation,wind_speed_10m,weather_code";
  private static final String DAILY_FIELDS =
      "temperature_2m_max,temperature_2m_min,precipitation_sum,weather_code";

  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final RestClient geocoding;
  private final RestClient forecast;
  private final RestClient archive;
  private final OpenMeteoMapper mapper;
  private final Clock clock;

  public OpenMeteoAdapter(
      RestClient.Builder builder,
      ClientProperties properties,
      OpenMeteoMapper mapper,
      Clock clock) {
    var openMeteo = properties.openMeteo();
    var requestFactory = new SimpleClientHttpRequestFactory();
    requestFactory.setConnectTimeout(openMeteo.connectTimeout());
    requestFactory.setReadTimeout(openMeteo.readTimeout());
    this.geocoding =
        builder.clone().baseUrl(openMeteo.geocodingUrl()).requestFactory(requestFactory).build();
    this.forecast =
        builder.clone().baseUrl(openMeteo.forecastUrl()).requestFactory(requestFactory).build();
    this.archive =
        builder.clone().baseUrl(openMeteo.archiveUrl()).requestFactory(requestFactory).build();
    this.mapper = mapper;
    this.clock = clock;
  }

  @Override
  public String name() {
    return NAME;
  }

  @Override
  @Cacheable("geocoding")
  @Retryable(
      includes = OpenMeteoServerException.class,
      maxRetries = 2,
      delay = 200,
      multiplier = 2,
      maxDelay = 2000,
      jitter = 100)
  public List<GeoPlace> geocode(String name) {
    var response =
        fetch(
            geocoding,
            GEOCODING,
            Map.of("name", name),
            uri ->
                uri.path("/v1/search")
                    .queryParam("name", "{name}")
                    .queryParam("count", 100)
                    .queryParam("language", "en"),
            GeocodingResponse.class);
    if (response == null) {
      throw OpenMeteoResponseException.unexpectedResponse(GEOCODING, "empty body");
    }
    if (response.results() == null) {
      return List.of();
    }
    return response.results().stream()
        .filter(result ->
            result.name() != null
                && result.countryCode() != null
                && result.latitude() != null
                && result.longitude() != null)
        .map(result ->
            mapper.toPlace(
                result.name(),
                result.admin1(),
                result.country(),
                result.countryCode(),
                result.latitude(),
                result.longitude(),
                result.population()))
        .toList();
  }

  @Override
  @Cacheable("weather-current")
  @Retryable(
      includes = OpenMeteoServerException.class,
      maxRetries = 2,
      delay = 200,
      multiplier = 2,
      maxDelay = 2000,
      jitter = 100)
  public CurrentConditions current(GeoPlace place) {
    var response =
        fetch(
            forecast,
            CURRENT,
            coordinates(place),
            uri -> located(uri.path("/v1/forecast")).queryParam("current", CURRENT_FIELDS),
            WeatherResponse.class);
    var current = response == null ? null : response.current();
    if (response == null
        || response.timezone() == null
        || current == null
        || current.time() == null
        || current.temperature() == null
        || current.precipitation() == null
        || current.windSpeed() == null
        || current.weatherCode() == null) {
      throw OpenMeteoResponseException.unexpectedResponse(CURRENT, "missing current values");
    }
    return mapper.toCurrent(
        LocalDateTime.parse(current.time()),
        response.timezone(),
        current.temperature(),
        current.precipitation(),
        current.windSpeed(),
        current.weatherCode(),
        clock.instant());
  }

  @Override
  @Cacheable("weather-forecast-day")
  @Retryable(
      includes = OpenMeteoServerException.class,
      maxRetries = 2,
      delay = 200,
      multiplier = 2,
      maxDelay = 2000,
      jitter = 100)
  public DailyWeather forecastDay(GeoPlace place, LocalDate date) {
    return day(forecast, FORECAST, "/v1/forecast", place, date);
  }

  @Override
  @Cacheable("weather-archive-day")
  @Retryable(
      includes = OpenMeteoServerException.class,
      maxRetries = 2,
      delay = 200,
      multiplier = 2,
      maxDelay = 2000,
      jitter = 100)
  public DailyWeather archiveDay(GeoPlace place, LocalDate date) {
    return day(archive, ARCHIVE, "/v1/archive", place, date);
  }

  private DailyWeather day(
      RestClient client, String request, String path, GeoPlace place, LocalDate date) {
    var variables = new HashMap<>(coordinates(place));
    variables.put("date", date.toString());
    var response =
        fetch(
            client,
            request,
            variables,
            uri ->
                located(uri.path(path))
                    .queryParam("daily", DAILY_FIELDS)
                    .queryParam("start_date", "{date}")
                    .queryParam("end_date", "{date}"),
            WeatherResponse.class);
    var daily = response == null ? null : response.daily();
    if (response == null
        || response.timezone() == null
        || daily == null
        || !date.toString().equals(first(daily.time()))
        || first(daily.maxTemperature()) == null
        || first(daily.minTemperature()) == null
        || first(daily.weatherCode()) == null) {
      throw OpenMeteoResponseException.unexpectedResponse(request, "no readings for " + date);
    }
    return mapper.toDay(
        date,
        response.timezone(),
        Objects.requireNonNull(first(daily.maxTemperature())),
        Objects.requireNonNull(first(daily.minTemperature())),
        first(daily.precipitation()),
        Objects.requireNonNull(first(daily.weatherCode())),
        clock.instant());
  }

  private static @Nullable String reason(HttpClientErrorException exception) {
    try {
      return JSON.readValue(exception.getResponseBodyAsString(), ErrorResponse.class).reason();
    } catch (RuntimeException unreadable) {
      return null;
    }
  }

  private static <T> @Nullable T first(@Nullable List<@Nullable T> values) {
    return values == null || values.isEmpty() ? null : values.getFirst();
  }

  private static Map<String, String> coordinates(GeoPlace place) {
    return Map.of(
        "latitude", place.latitude().toPlainString(),
        "longitude", place.longitude().toPlainString());
  }

  private static UriBuilder located(UriBuilder uri) {
    return uri.queryParam("latitude", "{latitude}")
        .queryParam("longitude", "{longitude}")
        .queryParam("timezone", "auto");
  }

  private <T> @Nullable T fetch(
      RestClient client,
      String request,
      Map<String, String> variables,
      Function<UriBuilder, UriBuilder> uri,
      Class<T> type) {
    try {
      return client.get().uri(builder -> uri.apply(builder).build(variables)).retrieve().body(type);
    } catch (HttpClientErrorException.TooManyRequests exception) {
      log.warn("Open-Meteo rate-limited request={}", request);
      throw OpenMeteoServerException.of(request, exception);
    } catch (HttpClientErrorException exception) {
      log.info(
          "Open-Meteo rejected request={} status={}", request, exception.getStatusCode().value());
      throw OpenMeteoClientException.of(
          request, exception.getStatusCode().value(), reason(exception));
    } catch (HttpServerErrorException | ResourceAccessException exception) {
      log.error("Open-Meteo failed request={}", request, exception);
      throw OpenMeteoServerException.of(request, exception);
    } catch (RestClientException exception) {
      log.error("Open-Meteo sent an unreadable body request={}", request, exception);
      throw OpenMeteoResponseException.unexpectedResponse(request, "unreadable body");
    }
  }
}
