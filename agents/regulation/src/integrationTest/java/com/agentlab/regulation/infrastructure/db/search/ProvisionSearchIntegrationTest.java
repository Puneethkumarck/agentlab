package com.agentlab.regulation.infrastructure.db.search;

import static com.agentlab.regulation.domain.corpus.ProvisionKind.ARTICLE;
import static com.agentlab.regulation.test.fixtures.ActFixtures.actOf;
import static com.agentlab.regulation.test.fixtures.ActFixtures.written;
import static com.agentlab.regulation.test.fixtures.SearchFixtures.atAngle;
import static com.agentlab.regulation.test.fixtures.SearchFixtures.provisionsAt;
import static com.agentlab.regulation.test.fixtures.SearchFixtures.provisionsSaying;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.regulation.RegulationIntegrationTest;
import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.ActFormat;
import com.agentlab.regulation.domain.corpus.CorpusRepository;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.search.ProvisionSearch;
import com.agentlab.regulation.domain.search.SearchEntry;
import com.agentlab.regulation.domain.search.SearchQuery;
import com.agentlab.regulation.domain.search.SearchResult;
import com.agentlab.regulation.domain.search.SearchableAct;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;

class ProvisionSearchIntegrationTest extends RegulationIntegrationTest {

  private static final ProvisionAddress OIL = ProvisionAddress.ofArticle("lamps", "1");
  private static final ProvisionAddress WICK = ProvisionAddress.ofArticle("lamps", "2");
  private static final ProvisionAddress GLASS = ProvisionAddress.ofArticle("lamps", "3");
  private static final ProvisionAddress UNSEARCHED = ProvisionAddress.ofArticle("lamps", "4");
  private static final ProvisionAddress BRONZE = ProvisionAddress.ofArticle("bells", "1");

  @Autowired private CorpusRepository repository;
  @Autowired private ProvisionSearch provisions;
  @Autowired private DSLContext sql;

  @BeforeEach
  void storeProvisionsWithVectorsSetByHand() {
    var lamps =
        new SearchableAct(
            actOf(
                "lamps",
                written(OIL, ARTICLE, "oil", "oil"),
                written(WICK, ARTICLE, "wick", "wick"),
                written(GLASS, ARTICLE, "glass", "glass"),
                written(UNSEARCHED, ARTICLE, "oil", "oil")),
            Map.of(
                OIL, new SearchEntry("Keepers store oil", List.of(atAngle(5))),
                WICK, new SearchEntry("Keepers trim the wick", List.of(atAngle(10))),
                GLASS, new SearchEntry("Glass is cleaned", List.of(atAngle(20)))));
    var bells =
        new SearchableAct(
            actOf("bells", written(BRONZE, ARTICLE, "bronze", "bronze")),
            Map.of(BRONZE, new SearchEntry("Bells are bronze", List.of(atAngle(20)))));
    sql.execute("DELETE FROM regulation.corpus");
    repository.replaceUnlessStored("by hand", () -> List.of(lamps, bells));
  }

  @Test
  void shouldWriteThePinpointInTheFormOfTheActsFormat() {
    // given
    var harbour = provisionsAt("harbour", 1);
    var details = harbour.act().details().toBuilder().format(ActFormat.US_PUBLIC_LAW).build();
    var law = new Act(details, harbour.act().provisions(), harbour.act().structure());
    repository.replaceUnlessStored("us", () -> List.of(new SearchableAct(law, harbour.entries())));

    // when
    var found = provisions.search(new SearchQuery("glass", List.of("harbour"), 5), atAngle(0));

    // then
    assertThat(found)
        .extracting(result -> result.pinpoint())
        .containsExactly("The harbour act § 1");
  }

  @Test
  void shouldMergeBothRankingsAndCarryTheRankOfEach() {
    // when
    var found = provisions.search(new SearchQuery("storing oil", List.of("lamps"), 20), atAngle(0));

    // then
    assertThat(found)
        .containsExactly(
            new SearchResult(OIL, "The lamps act Art. 1", "Scope", "oil", 1, 1, "Land of lamps"),
            new SearchResult(
                WICK, "The lamps act Art. 2", "Scope", "wick", 2, null, "Land of lamps"),
            new SearchResult(
                GLASS, "The lamps act Art. 3", "Scope", "glass", 3, null, "Land of lamps"));
  }

  @Test
  void shouldFindAnyOfTheWordsAndNotOnlyAllOfThem() {
    // when
    var found =
        provisions.search(
            new SearchQuery("Which oil & wick, or glass?", List.of(), 20), atAngle(0));

    // then
    assertThat(found)
        .filteredOn(result -> result.wordRank() != null)
        .extracting(SearchResult::address)
        .containsExactlyInAnyOrder(OIL, WICK, GLASS);
  }

  @Test
  void shouldRankAProvisionOnceByTheClosestOfItsPieces() {
    // given
    var harbour = provisionsAt("harbour", 2);
    var entries = new HashMap<>(harbour.entries());
    var inPieces = ProvisionAddress.ofArticle("harbour", "2");
    entries.put(inPieces, new SearchEntry("glass", List.of(atAngle(80), atAngle(0), atAngle(60))));
    repository.replaceUnlessStored(
        "in pieces", () -> List.of(new SearchableAct(harbour.act(), entries)));

    // when
    var found = provisions.search(new SearchQuery("quay", List.of("harbour"), 5), atAngle(0));

    // then
    assertThat(found)
        .extracting(SearchResult::address, SearchResult::meaningRank)
        .containsExactly(tuple(inPieces, 1), tuple(ProvisionAddress.ofArticle("harbour", "1"), 2));
  }

  @Test
  void shouldRankEqualDistancesByAddress() {
    // when
    var found = provisions.search(new SearchQuery("the", List.of(), 20), atAngle(20));

    // then
    assertThat(found)
        .extracting(SearchResult::address)
        .startsWith(BRONZE, GLASS)
        .containsExactlyInAnyOrder(BRONZE, GLASS, OIL, WICK);
  }

  @Test
  void shouldRankOnlyTheNamedActs() {
    // when
    var found = provisions.search(new SearchQuery("oil", List.of("bells"), 20), atAngle(0));

    // then
    assertThat(found)
        .containsExactly(
            new SearchResult(
                BRONZE, "The bells act Art. 1", "Scope", "bronze", 1, null, "Land of bells"));
  }

  @Test
  void shouldGiveNoMoreThanTheLimit() {
    // when
    var found = provisions.search(new SearchQuery("oil", List.of(), 2), atAngle(0));

    // then
    assertThat(found).extracting(SearchResult::address).containsExactly(OIL, WICK);
  }

  @Test
  void shouldOrderEqualScoresByAddress() {
    // given
    var byWordsOnly = ProvisionAddress.ofArticle("words", "1");
    var words =
        new SearchableAct(
            actOf("words", written(byWordsOnly, ARTICLE, "oil", "oil")),
            Map.of(byWordsOnly, new SearchEntry("Keepers store oil", List.of(atAngle(90)))));
    repository.replaceUnlessStored("tie", () -> List.of(words, provisionsAt("meaning", 20)));

    // when
    var found = provisions.search(new SearchQuery("oil", List.of(), 2), atAngle(0));

    // then
    assertThat(found)
        .extracting(
            result -> result.address().toString(),
            SearchResult::meaningRank,
            SearchResult::wordRank)
        .containsExactly(tuple("meaning:1", 1, null), tuple("words:1", null, 1));
  }

  @Test
  void shouldRankTwentyByEachWay() {
    // given
    repository.replaceUnlessStored("many", () -> List.of(provisionsAt("many", 25)));

    // when
    var found = provisions.search(new SearchQuery("glass", List.of(), 100), atAngle(90));

    // then
    assertThat(found).filteredOn(result -> result.meaningRank() != null).hasSize(20);
    assertThat(found).filteredOn(result -> result.wordRank() != null).hasSize(20);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("textsOfWhichTheSecondIsFirst")
  void shouldWeighTheWords(String why, String words, List<String> texts) {
    // given
    repository.replaceUnlessStored(
        why, () -> List.of(provisionsSaying("weighed", texts.toArray(String[]::new))));

    // when
    var found = provisions.search(new SearchQuery(words, List.of(), 20), atAngle(0));

    // then
    assertThat(found)
        .filteredOn(result -> Objects.equals(result.wordRank(), 1))
        .extracting(result -> result.address().toString())
        .containsExactly("weighed:2");
  }

  private static Stream<Arguments> textsOfWhichTheSecondIsFirst() {
    return Stream.of(
        arguments(
            "a short one about the words before a long one that repeats a common one",
            "interest on tokens",
            List.of("Tokens register issuer ".repeat(20), "Interest on tokens", "Tokens")),
        arguments(
            "a short one before a long one with the same word",
            "oil",
            List.of("Oil " + "wick ".repeat(30), "Oil wick")),
        arguments(
            "a rare word before a common one",
            "oil wick",
            List.of("Wick lamp", "Oil lamp", "Wick lamp", "Wick lamp")),
        arguments(
            "two words once before one word often",
            "oil wick",
            List.of("Oil oil oil oil oil", "Oil wick lamp lamp lamp", "Wick lamp lamp lamp lamp")));
  }

  @Test
  void shouldCountWordsInTheSearchedActsOnly() {
    // given
    repository.replaceUnlessStored(
        "two acts",
        () ->
            List.of(
                provisionsSaying("searched", "Wick lamp", "Oil lamp", "Wick lamp"),
                provisionsSaying("other", "Oil", "Oil", "Oil", "Oil", "Oil")));

    // when
    var found = provisions.search(new SearchQuery("oil wick", List.of("searched"), 20), atAngle(0));

    // then
    assertThat(found)
        .filteredOn(result -> Objects.equals(result.wordRank(), 1))
        .extracting(result -> result.address().toString())
        .containsExactly("searched:2");
  }
}
