package com.agentlab.research.domain.weather;

import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.FIXED_CLOCK;
import static com.agentlab.research.test.fixtures.WeatherFixtures.LISBON;
import static com.agentlab.research.test.fixtures.WeatherFixtures.LISBON_DAY;
import static com.agentlab.research.test.fixtures.WeatherFixtures.LISBON_NOW;
import static com.agentlab.research.test.fixtures.WeatherFixtures.LISBON_NOW_SOURCE;
import static com.agentlab.research.test.fixtures.WeatherFixtures.OPEN_METEO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.research.domain.exceptions.InvalidToolArgumentException;
import com.agentlab.research.domain.report.WeatherSource;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WeatherLookupTest {

  @Mock private WeatherProvider provider;

  @Test
  void shouldGiveCurrentConditionsWithoutDate() {
    // given
    given(provider.name()).willReturn(OPEN_METEO);
    given(provider.geocode("Lisbon")).willReturn(List.of(LISBON));
    given(provider.current(LISBON)).willReturn(LISBON_NOW);

    // when
    var weather = lookup().read("Lisbon", null);

    // then
    assertThat(weather).isEqualTo(new WeatherRead(LISBON_NOW_SOURCE, LISBON_NOW));
  }

  @ParameterizedTest
  @ValueSource(strings = {"2026-09-16", "2026-12-17", "2027-01-02"})
  void shouldUseForecastFrom92DaysAgoTo16DaysAhead(String day) {
    // given
    var date = LocalDate.parse(day);
    given(provider.name()).willReturn(OPEN_METEO);
    given(provider.geocode("Lisbon")).willReturn(List.of(LISBON));
    given(provider.forecastDay(LISBON, date)).willReturn(LISBON_DAY);

    // when
    var weather = lookup().read("Lisbon", date);

    // then
    assertThat(weather)
        .isEqualTo(
            new WeatherRead(
                new WeatherSource(OPEN_METEO, LISBON, date, LISBON_DAY.fetchedAt()), LISBON_DAY));
  }

  @ParameterizedTest
  @ValueSource(strings = {"1940-01-01", "2026-09-15"})
  void shouldUseArchiveBefore92DaysAgo(String day) {
    // given
    var date = LocalDate.parse(day);
    given(provider.name()).willReturn(OPEN_METEO);
    given(provider.geocode("Lisbon")).willReturn(List.of(LISBON));
    given(provider.archiveDay(LISBON, date)).willReturn(LISBON_DAY);

    // when
    var weather = lookup().read("Lisbon", date);

    // then
    assertThat(weather.reading()).isEqualTo(LISBON_DAY);
    then(provider).should().archiveDay(LISBON, date);
  }

  @ParameterizedTest
  @ValueSource(strings = {"1939-12-31", "2027-01-03"})
  void shouldRejectDateOutOfRangeWithoutCallingProvider(String day) {
    // when/then
    assertThatThrownBy(() -> lookup().read("Lisbon", LocalDate.parse(day)))
        .isInstanceOf(InvalidToolArgumentException.class)
        .hasMessage("date %s is outside 1940-01-01 to 2027-01-02".formatted(day));
    then(provider).shouldHaveNoInteractions();
  }

  @Test
  void shouldRejectMissingPlace() {
    // when/then
    assertThatThrownBy(() -> lookup().read(null, null))
        .isInstanceOf(InvalidToolArgumentException.class)
        .hasMessage("place must not be blank");
    then(provider).shouldHaveNoInteractions();
  }

  @Test
  void shouldStampSourceWithReadingFetchTime() {
    // given
    var earlier = Instant.parse("2026-12-17T09:25:00Z");
    var cached =
        new CurrentConditions(
            LISBON_NOW.time(),
            LISBON_NOW.timezone(),
            LISBON_NOW.temperatureC(),
            LISBON_NOW.precipitationMm(),
            LISBON_NOW.windSpeedKmh(),
            LISBON_NOW.weatherCode(),
            earlier);
    given(provider.name()).willReturn(OPEN_METEO);
    given(provider.geocode("Lisbon")).willReturn(List.of(LISBON));
    given(provider.current(LISBON)).willReturn(cached);

    // when
    var weather = lookup().read("Lisbon, PT", null);

    // then
    assertThat(weather.source()).isEqualTo(new WeatherSource(OPEN_METEO, LISBON, null, earlier));
  }

  private WeatherLookup lookup() {
    return new WeatherLookup(provider, FIXED_CLOCK);
  }
}
