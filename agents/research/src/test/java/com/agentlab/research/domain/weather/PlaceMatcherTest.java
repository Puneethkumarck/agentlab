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
  private static final GeoPlace LONDON =
      new GeoPlace(
          "London", "England", "United Kingdom", "GB", BigDecimal.ONE, BigDecimal.ONE, 8961989L);
  private static final GeoPlace LONDON_ONTARIO =
      new GeoPlace("London", "Ontario", "Canada", "CA", BigDecimal.TEN, BigDecimal.TEN, 346765L);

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
  @ValueSource(
      strings = {
        "Paris, Texas",
        "Paris, us",
        "Paris, USA",
        "Paris, United States",
        "Paris, Texas, US"
      })
  void shouldKeepOnlyCandidatesMatchingEveryQualifier(String query) {
    // when
    var place = PlaceMatcher.choose(query, PARISES);

    // then
    assertThat(place).isEqualTo(PARIS_TEXAS);
  }

  @ParameterizedTest
  @ValueSource(strings = {"Paris, Ile-de-France", "paris, île-de-france, fr", "PARIS, France"})
  void shouldMatchIgnoringCaseAndAccents(String query) {
    // when
    var place = PlaceMatcher.choose(query, PARISES);

    // then
    assertThat(place).isEqualTo(PARIS_FRANCE);
  }

  @Test
  void shouldMatchRegionByLeadingWords() {
    // given
    var paris =
        new GeoPlace(
            "Paris",
            "Île-de-France Region",
            "France",
            "FR",
            BigDecimal.ONE,
            BigDecimal.ONE,
            2138551L);

    // when
    var place = PlaceMatcher.choose("Paris, Île-de-France", List.of(PARIS_TEXAS, paris));

    // then
    assertThat(place).isEqualTo(paris);
  }

  @Test
  void shouldMapUkToGreatBritain() {
    // when
    var place = PlaceMatcher.choose("London, UK", List.of(LONDON_ONTARIO, LONDON));

    // then
    assertThat(place).isEqualTo(LONDON);
  }

  @Test
  void shouldPreferExactNameOverLargerFuzzyMatch() {
    // given
    var barinas =
        new GeoPlace(
            "Barinas", "Barinas", "Venezuela", "VE", BigDecimal.ONE, BigDecimal.ONE, 397279L);
    var bari =
        new GeoPlace("Bari", "Apulia", "Italy", "IT", BigDecimal.TEN, BigDecimal.TEN, 316491L);

    // when
    var place = PlaceMatcher.choose("Bari", List.of(barinas, bari));

    // then
    assertThat(place).isEqualTo(bari);
  }

  @Test
  void shouldFallBackToFuzzyMatchesWhenNoNameIsExact() {
    // when
    var place = PlaceMatcher.choose("Lisboa", List.of(LISBON));

    // then
    assertThat(place).isEqualTo(LISBON);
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
    // when
    var label = PARIS_FRANCE.label();

    // then
    assertThat(label).isEqualTo("Paris, Île-de-France, FR");
  }

  @Test
  void shouldLabelPlaceWithoutRegionByCountryCode() {
    // given
    var palikir = new GeoPlace("Palikir", null, null, "FM", BigDecimal.ONE, BigDecimal.ONE, 4645L);

    // when
    var label = palikir.label();

    // then
    assertThat(label).isEqualTo("Palikir, FM");
  }
}
