package com.agentlab.research.domain.weather;

import static com.agentlab.research.test.fixtures.WeatherFixtures.LISBON;
import static com.agentlab.research.test.fixtures.WeatherFixtures.PARIS_FRANCE;
import static com.agentlab.research.test.fixtures.WeatherFixtures.PARIS_TEXAS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.research.domain.exceptions.PlaceNotFoundException;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PlaceMatcherTest {

  private static final List<GeoPlace> PARISES = List.of(PARIS_TEXAS, PARIS_FRANCE);

  @Test
  void shouldGeocodeOnlyNameBeforeFirstComma() {
    // when
    var name = PlaceMatcher.name("  Paris , Texas, US ");

    // then
    assertThat(name).isEqualTo("Paris");
  }

  @Test
  void shouldPickLargestPopulationWithoutQualifier() {
    // when
    var place = PlaceMatcher.choose("Paris", PARISES);

    // then
    assertThat(place).isEqualTo(PARIS_FRANCE);
  }

  @ParameterizedTest
  @ValueSource(strings = {"Paris, Texas", "Paris, us", "Paris, United States"})
  void shouldKeepOnlyCandidatesMatchingQualifier(String query) {
    // when
    var place = PlaceMatcher.choose(query, PARISES);

    // then
    assertThat(place).isEqualTo(PARIS_TEXAS);
  }

  @Test
  void shouldKeepGeocodingOrderOnTieOrMissingPopulation() {
    // given
    var first =
        new GeoPlace(
            "Springfield", "Illinois", "United States", "US", BigDecimal.ONE, BigDecimal.ONE, null);
    var second =
        new GeoPlace(
            "Springfield", "Missouri", "United States", "US", BigDecimal.TEN, BigDecimal.TEN, null);

    // when
    var place = PlaceMatcher.choose("Springfield", List.of(first, second));

    // then
    assertThat(place).isEqualTo(first);
  }

  @Test
  void shouldNotFindPlaceWhenQualifierMatchesNoCandidate() {
    // when/then
    assertThatThrownBy(() -> PlaceMatcher.choose("Paris, Japan", PARISES))
        .isInstanceOf(PlaceNotFoundException.class)
        .hasMessage("No place matches Paris, Japan");
  }

  @Test
  void shouldNotFindPlaceWithoutCandidates() {
    // when/then
    assertThatThrownBy(() -> PlaceMatcher.choose("Atlantis", List.of()))
        .isInstanceOf(PlaceNotFoundException.class)
        .hasMessage("No place matches Atlantis");
  }

  @Test
  void shouldLabelPlaceWithRegionAndCountryCode() {
    // then
    assertThat(LISBON.label()).isEqualTo("Lisbon, Lisbon, PT");
    assertThat(PARIS_FRANCE.label()).isEqualTo("Paris, Île-de-France, FR");
  }
}
