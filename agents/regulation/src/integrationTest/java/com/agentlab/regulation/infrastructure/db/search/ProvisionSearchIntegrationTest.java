package com.agentlab.regulation.infrastructure.db.search;

import static com.agentlab.regulation.domain.corpus.ProvisionKind.ARTICLE;
import static com.agentlab.regulation.test.fixtures.ActFixtures.actOf;
import static com.agentlab.regulation.test.fixtures.ActFixtures.written;
import static com.agentlab.regulation.test.fixtures.SearchFixtures.atAngle;
import static java.util.stream.Collectors.toMap;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.RegulationIntegrationTest;
import com.agentlab.regulation.domain.corpus.CorpusRepository;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.search.ProvisionSearch;
import com.agentlab.regulation.domain.search.SearchEntry;
import com.agentlab.regulation.domain.search.SearchQuery;
import com.agentlab.regulation.domain.search.SearchResult;
import com.agentlab.regulation.domain.search.SearchableAct;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
                OIL, new SearchEntry("Keepers store oil", atAngle(30)),
                WICK, new SearchEntry("Keepers trim the wick", atAngle(10)),
                GLASS, new SearchEntry("Glass is cleaned", atAngle(20))));
    var bells =
        new SearchableAct(
            actOf("bells", written(BRONZE, ARTICLE, "bronze", "bronze")),
            Map.of(BRONZE, new SearchEntry("Bells are bronze", atAngle(20))));
    sql.execute("DELETE FROM regulation.corpus");
    repository.replaceUnlessStored("by hand", () -> List.of(lamps, bells));
  }

  @Test
  void shouldMergeBothRankingsAndCarryTheRankOfEach() {
    // when
    var found = provisions.search(new SearchQuery("storing oil", List.of("lamps"), 20), atAngle(0));

    // then
    assertThat(found)
        .containsExactly(
            new SearchResult(OIL, "The lamps act Art. 1", "Scope", "oil", 3, 1),
            new SearchResult(WICK, "The lamps act Art. 2", "Scope", "wick", 1, null),
            new SearchResult(GLASS, "The lamps act Art. 3", "Scope", "glass", 2, null));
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
  void shouldOrderEqualScoresByAddress() {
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
            new SearchResult(BRONZE, "The bells act Art. 1", "Scope", "bronze", 1, null));
  }

  @Test
  void shouldGiveNoMoreThanTheLimit() {
    // when
    var found = provisions.search(new SearchQuery("oil", List.of(), 2), atAngle(0));

    // then
    assertThat(found).extracting(SearchResult::address).containsExactly(OIL, WICK);
  }

  @Test
  void shouldRankTwentyByMeaning() {
    // given
    var addresses =
        IntStream.rangeClosed(1, 25)
            .mapToObj(number -> ProvisionAddress.ofArticle("many", String.valueOf(number)))
            .toList();
    var many =
        new SearchableAct(
            actOf(
                "many",
                addresses.stream()
                    .map(address -> written(address, ARTICLE, "text", "text"))
                    .toArray(Provision[]::new)),
            addresses.stream()
                .collect(
                    toMap(
                        address -> address,
                        address ->
                            new SearchEntry(
                                "text", atAngle(Integer.parseInt(address.article()))))));
    repository.replaceUnlessStored("many", () -> List.of(many));

    // when
    var found = provisions.search(new SearchQuery("nothing", List.of(), 100), atAngle(0));

    // then
    assertThat(found)
        .extracting(SearchResult::address)
        .containsExactlyElementsOf(addresses.subList(0, 20));
  }
}
