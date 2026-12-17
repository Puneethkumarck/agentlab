package com.agentlab.research.infrastructure.client.openmeteo;

import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.FETCHED_AT;
import static com.agentlab.research.test.fixtures.WeatherFixtures.DAY;
import static com.agentlab.research.test.fixtures.WeatherFixtures.LISBON;
import static com.agentlab.research.test.fixtures.WeatherFixtures.LISBON_DAY;
import static com.agentlab.research.test.fixtures.WeatherFixtures.LISBON_NOW;
import static com.agentlab.research.test.fixtures.WeatherFixtures.PARIS_FRANCE;
import static com.agentlab.research.test.fixtures.WeatherFixtures.PARIS_TEXAS;
import static com.agentlab.research.test.stubs.openmeteo.OpenMeteoStubs.current;
import static com.agentlab.research.test.stubs.openmeteo.OpenMeteoStubs.day;
import static com.agentlab.research.test.stubs.openmeteo.OpenMeteoStubs.place;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.research.application.config.ClientProperties;
import com.agentlab.research.domain.exceptions.OpenMeteoClientException;
import com.agentlab.research.domain.exceptions.OpenMeteoResponseException;
import com.agentlab.research.domain.exceptions.OpenMeteoServerException;
import com.agentlab.research.domain.weather.DailyWeather;
import com.agentlab.research.domain.weather.GeoPlace;
import com.agentlab.research.domain.weather.WeatherProvider;
import com.agentlab.research.infrastructure.client.openmeteo.mapper.OpenMeteoMapperImpl;
import com.agentlab.research.infrastructure.config.ResilienceConfiguration;
import com.agentlab.research.test.config.FixedClockConfiguration;
import com.agentlab.research.test.stubs.openmeteo.OpenMeteoStubs;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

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
      OpenMeteoAdapter.class,
      OpenMeteoMapperImpl.class,
      ResilienceConfiguration.class,
      FixedClockConfiguration.class,
      OpenMeteoAdapterIntegrationTest.Wiring.class
    })
class OpenMeteoAdapterIntegrationTest {

  private static final String LISBON_LATITUDE = "38.71667";
  private static final String LISBON_LONGITUDE = "-9.13333";

  private final OpenMeteoStubs stubs = new OpenMeteoStubs(SharedWireMock.server());

  @Autowired private WeatherProvider adapter;

  @DynamicPropertySource
  static void openMeteo(DynamicPropertyRegistry registry) {
    registry.add(
        "application.clients.open-meteo.geocoding-url",
        () -> SharedWireMock.baseUrl() + OpenMeteoStubs.GEOCODING_PATH);
    registry.add(
        "application.clients.open-meteo.forecast-url",
        () -> SharedWireMock.baseUrl() + OpenMeteoStubs.FORECAST_PATH);
    registry.add(
        "application.clients.open-meteo.archive-url",
        () -> SharedWireMock.baseUrl() + OpenMeteoStubs.ARCHIVE_PATH);
    registry.add("application.clients.open-meteo.connect-timeout", () -> "2s");
    registry.add("application.clients.open-meteo.read-timeout", () -> "1s");
  }

  @BeforeEach
  void resetWireMock() {
    SharedWireMock.server().resetAll();
  }

  @Test
  void shouldGeocodeCandidatesInOrder() {
    // given
    stubs.stubGeocode(
        "Paris",
        place("Paris", "Texas", "United States", "US", "33.66094", "-95.55551", 24782),
        place("Paris", "Île-de-France", "France", "FR", "48.85341", "2.3488", 2138551));

    // when
    var places = adapter.geocode("Paris");

    // then
    assertThat(places).isEqualTo(List.of(PARIS_TEXAS, PARIS_FRANCE));
  }

  @Test
  void shouldReturnNoCandidatesWhenNothingMatches() {
    // given
    stubs.stubGeocode("Atlantis");

    // when
    var places = adapter.geocode("Atlantis");

    // then
    assertThat(places).isEmpty();
  }

  @Test
  void shouldSendNameWithPlusAndBracesAsText() {
    // given
    stubs.stubGeocode(
        "St+John {x}", place("Lisbon", "Lisbon", "Portugal", "PT", "38.71667", "-9.13333", 517802));

    // when
    var places = adapter.geocode("St+John {x}");

    // then
    assertThat(places).isEqualTo(List.of(LISBON));
  }

  @Test
  void shouldReadCurrentConditions() {
    // given
    stubs.stubCurrent(
        LISBON_LATITUDE,
        LISBON_LONGITUDE,
        current("Europe/Lisbon", "2026-12-17T09:30", "14.2", "0.0", "11.5", 3));

    // when
    var now = adapter.current(LISBON);

    // then
    assertThat(now).isEqualTo(LISBON_NOW);
  }

  @Test
  void shouldReadForecastDay() {
    // given
    stubs.stubForecastDay(
        LISBON_LATITUDE,
        LISBON_LONGITUDE,
        "2026-12-20",
        day("Europe/Lisbon", "2026-12-20", "16.1", "9.4", "2.3", 61));

    // when
    var reading = adapter.forecastDay(LISBON, DAY);

    // then
    assertThat(reading).isEqualTo(LISBON_DAY);
  }

  @Test
  void shouldReadArchiveDay() {
    // given
    var date = LocalDate.parse("1990-06-01");
    stubs.stubArchiveDay(
        LISBON_LATITUDE,
        LISBON_LONGITUDE,
        "1990-06-01",
        day("Europe/Lisbon", "1990-06-01", "24.0", "15.5", "0.0", 1));

    // when
    var reading = adapter.archiveDay(LISBON, date);

    // then
    assertThat(reading)
        .isEqualTo(
            new DailyWeather(
                date,
                "Europe/Lisbon",
                new BigDecimal("24.0"),
                new BigDecimal("15.5"),
                new BigDecimal("0.0"),
                1,
                FETCHED_AT));
  }

  @Test
  void shouldKeepDayWithoutPrecipitation() {
    // given
    var date = LocalDate.parse("1940-01-01");
    stubs.stubArchiveDay(
        LISBON_LATITUDE,
        LISBON_LONGITUDE,
        "1940-01-01",
        day("Europe/Lisbon", "1940-01-01", "13.6", "8.9", "null", 3));

    // when
    var reading = adapter.archiveDay(LISBON, date);

    // then
    assertThat(reading)
        .isEqualTo(
            new DailyWeather(
                date,
                "Europe/Lisbon",
                new BigDecimal("13.6"),
                new BigDecimal("8.9"),
                null,
                3,
                FETCHED_AT));
  }

  @Test
  void shouldKeepCandidateWithoutCountryName() {
    // given
    stubs.stubGeocode(
        "Palikir",
        okJson(
            "{\"results\":[{\"name\":\"Palikir\",\"latitude\":6.92477,\"longitude\":158.16109,"
                + "\"country_code\":\"FM\",\"population\":4645}]}"));

    // when
    var places = adapter.geocode("Palikir");

    // then
    assertThat(places)
        .isEqualTo(
            List.of(
                new GeoPlace(
                    "Palikir",
                    null,
                    null,
                    "FM",
                    new BigDecimal("6.92477"),
                    new BigDecimal("158.16109"),
                    4645L)));
  }

  @Test
  void shouldRejectDayWithoutReadings() {
    // given
    stubs.stubArchiveDay(
        LISBON_LATITUDE,
        LISBON_LONGITUDE,
        "1990-06-01",
        day("Europe/Lisbon", "1990-06-01", "null", "null", "null", 1));

    // when/then
    assertThatThrownBy(() -> adapter.archiveDay(LISBON, LocalDate.parse("1990-06-01")))
        .isInstanceOf(OpenMeteoResponseException.class)
        .hasMessage(
            "Open-Meteo sent an unusable response to the archive request: no readings for 1990-06-01");
  }

  @Test
  void shouldRejectWithoutRetryOnClientError() {
    // given
    stubs.stubForecastDay(
        LISBON_LATITUDE,
        LISBON_LONGITUDE,
        "2026-12-20",
        aResponse()
            .withStatus(400)
            .withHeader("Content-Type", "application/json")
            .withBody("{\"error\":true,\"reason\":\"out of range\"}"));

    // when/then
    assertThatThrownBy(() -> adapter.forecastDay(LISBON, DAY))
        .isInstanceOf(OpenMeteoClientException.class)
        .hasMessage("Open-Meteo rejected the forecast request with status 400: out of range");
  }

  @Test
  void shouldRetryServerErrorThenFail() {
    // given
    stubs.stubGeocode("Lisbon", aResponse().withStatus(502));

    // when/then
    assertThatThrownBy(() -> adapter.geocode("Lisbon"))
        .isInstanceOf(OpenMeteoServerException.class)
        .hasMessage("Open-Meteo is unavailable for the geocoding request");
    assertThat(stubs.geocodeRequestCount("Lisbon")).isEqualTo(3);
  }

  @Test
  void shouldRetryRateLimitThenFailAsUnavailable() {
    // given
    stubs.stubGeocode("Lisbon", aResponse().withStatus(429));

    // when/then
    assertThatThrownBy(() -> adapter.geocode("Lisbon"))
        .isInstanceOf(OpenMeteoServerException.class)
        .hasMessage("Open-Meteo is unavailable for the geocoding request");
    assertThat(stubs.geocodeRequestCount("Lisbon")).isEqualTo(3);
  }

  @Test
  void shouldTimeOutGeocoding() {
    // given
    stubs.stubGeocode("Lisbon", okJson("{}").withFixedDelay(1500));

    // when/then
    assertThatThrownBy(() -> adapter.geocode("Lisbon"))
        .isInstanceOf(OpenMeteoServerException.class)
        .hasMessage("Open-Meteo is unavailable for the geocoding request");
  }

  @Test
  void shouldTimeOutArchive() {
    // given
    stubs.stubArchiveDay(
        LISBON_LATITUDE, LISBON_LONGITUDE, "1990-06-01", okJson("{}").withFixedDelay(1500));

    // when/then
    assertThatThrownBy(() -> adapter.archiveDay(LISBON, LocalDate.parse("1990-06-01")))
        .isInstanceOf(OpenMeteoServerException.class)
        .hasMessage("Open-Meteo is unavailable for the archive request");
  }

  @Test
  void shouldTreatReadTimeoutAsServerFailure() {
    // given
    stubs.stubCurrent(LISBON_LATITUDE, LISBON_LONGITUDE, okJson("{}").withFixedDelay(1500));

    // when/then
    assertThatThrownBy(() -> adapter.current(LISBON)).isInstanceOf(OpenMeteoServerException.class);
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
