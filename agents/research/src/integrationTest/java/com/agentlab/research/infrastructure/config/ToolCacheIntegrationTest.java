package com.agentlab.research.infrastructure.config;

import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR;
import static com.agentlab.research.test.fixtures.WeatherFixtures.LISBON;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_EXTRACT;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_REVISION;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_TITLE;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_URL;
import static com.agentlab.research.test.stubs.wikipedia.WikipediaStubs.article;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.research.ResearchIntegrationTest;
import com.agentlab.research.domain.exchange.ExchangeRateProvider;
import com.agentlab.research.domain.weather.WeatherProvider;
import com.agentlab.research.domain.wikipedia.WikipediaProvider;
import com.agentlab.research.test.stubs.frankfurter.FrankfurterStubs;
import com.agentlab.research.test.stubs.openmeteo.OpenMeteoStubs;
import com.agentlab.research.test.stubs.wikipedia.WikipediaStubs;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;

class ToolCacheIntegrationTest extends ResearchIntegrationTest {

  private final WikipediaStubs wikipediaStubs = new WikipediaStubs(SharedWireMock.server());
  private final OpenMeteoStubs openMeteoStubs = new OpenMeteoStubs(SharedWireMock.server());
  private final FrankfurterStubs frankfurterStubs = new FrankfurterStubs(SharedWireMock.server());

  @Autowired private WikipediaProvider wikipedia;
  @Autowired private ExchangeRateProvider exchangeRates;
  @Autowired private WeatherProvider weather;
  @Autowired private CacheManager cacheManager;

  @BeforeEach
  void reset() {
    SharedWireMock.server().resetAll();
    cacheManager.getCacheNames().forEach(name -> cacheManager.getCache(name).clear());
  }

  @Test
  void shouldReadSamePageOnceWithinTtl() {
    // given
    wikipediaStubs.stubPage(
        OCEANARIUM_TITLE,
        article(OCEANARIUM_TITLE, OCEANARIUM_URL, OCEANARIUM_REVISION, OCEANARIUM_EXTRACT));
    var first = wikipedia.page(OCEANARIUM_TITLE);

    // when
    var second = wikipedia.page(OCEANARIUM_TITLE);

    // then
    assertThat(second).isEqualTo(first);
    assertThat(wikipediaStubs.pageRequestCount(OCEANARIUM_TITLE)).isEqualTo(1);
  }

  @Test
  void shouldSearchSameQueryOnceWithinTtl() {
    // given
    wikipediaStubs.stubSearch(
        "Lisbon Oceanarium", WikipediaStubs.hit(OCEANARIUM_TITLE, "an aquarium"));
    var first = wikipedia.search("Lisbon Oceanarium");

    // when
    var second = wikipedia.search("Lisbon Oceanarium");

    // then
    assertThat(second).isEqualTo(first);
    assertThat(wikipediaStubs.searchRequestCount("Lisbon Oceanarium")).isEqualTo(1);
  }

  @Test
  void shouldGeocodeSamePlaceOnceWithinTtl() {
    // given
    openMeteoStubs.stubGeocode(
        "Lisbon",
        OpenMeteoStubs.place("Lisbon", "Lisbon", "Portugal", "PT", "38.71667", "-9.13333", 517802));
    var first = weather.geocode("Lisbon");

    // when
    var second = weather.geocode("Lisbon");

    // then
    assertThat(second).isEqualTo(first);
    assertThat(openMeteoStubs.geocodeRequestCount("Lisbon")).isEqualTo(1);
  }

  @Test
  void shouldReadSameCurrentConditionsOnceWithinTtl() {
    // given
    openMeteoStubs.stubCurrent(
        "38.71667",
        "-9.13333",
        OpenMeteoStubs.current("Europe/Lisbon", "2026-12-17T09:30", "14.2", "0.0", "11.5", 3));
    var first = weather.current(LISBON);

    // when
    var second = weather.current(LISBON);

    // then
    assertThat(second).isEqualTo(first);
    assertThat(openMeteoStubs.currentRequestCount()).isEqualTo(1);
  }

  @Test
  void shouldReadSameForecastAndArchiveDaysOnceEach() {
    // given
    openMeteoStubs.stubForecastDay(
        "38.71667",
        "-9.13333",
        "2026-12-20",
        OpenMeteoStubs.day("Europe/Lisbon", "2026-12-20", "16.1", "9.4", "2.3", 61));
    openMeteoStubs.stubArchiveDay(
        "38.71667",
        "-9.13333",
        "1990-06-01",
        OpenMeteoStubs.day("Europe/Lisbon", "1990-06-01", "24.0", "15.5", "0.0", 1));
    var forecastDay = LocalDate.parse("2026-12-20");
    var archiveDay = LocalDate.parse("1990-06-01");
    weather.forecastDay(LISBON, forecastDay);
    weather.forecastDay(LISBON, forecastDay);
    weather.archiveDay(LISBON, archiveDay);

    // when
    weather.archiveDay(LISBON, archiveDay);

    // then
    assertThat(openMeteoStubs.dayRequestCount("2026-12-20")).isEqualTo(1);
    assertThat(openMeteoStubs.dayRequestCount("1990-06-01")).isEqualTo(1);
  }

  @Test
  void shouldFetchSameRateOnceWithinTtl() {
    // given
    frankfurterStubs.stubLatestRate("NOK", "EUR", "2026-12-16", "0.0851");
    var first = exchangeRates.rate(NOK_EUR, null);

    // when
    var second = exchangeRates.rate(NOK_EUR, null);

    // then
    assertThat(second).isEqualTo(first);
    assertThat(frankfurterStubs.latestRequestCount()).isEqualTo(1);
  }

  @Test
  void shouldConfigureEachToolCache() {
    // when
    var cacheNames = cacheManager.getCacheNames();

    // then
    assertThat(cacheNames)
        .containsExactlyInAnyOrder(
            "wikipedia-search",
            "wikipedia-page",
            "exchange-rate",
            "geocoding",
            "weather-current",
            "weather-forecast-day",
            "weather-archive-day");
  }
}
