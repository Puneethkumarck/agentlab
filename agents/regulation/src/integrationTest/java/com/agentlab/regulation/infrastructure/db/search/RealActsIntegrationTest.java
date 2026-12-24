package com.agentlab.regulation.infrastructure.db.search;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.RegulationIntegrationTest;
import com.agentlab.regulation.domain.corpus.LawStructure;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.search.ProvisionLookup;
import com.agentlab.regulation.domain.search.SearchQuery;

import java.util.List;

import org.jooq.DSLContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

class RealActsIntegrationTest extends RegulationIntegrationTest {

  @DynamicPropertySource
  static void realActs(DynamicPropertyRegistry registry) {
    registry.add("regulation.corpus.directory", () -> "corpus");
    registry.add("regulation.corpus.local-directory", () -> "build/no-local-acts");
  }

  @Autowired private ProvisionLookup handler;
  @Autowired private LawStructure structure;
  @Autowired private DSLContext dsl;

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "Can e-money token holders earn interest?|50",
        "What must an issuer of asset-referenced tokens hold in its reserve of assets?|36",
        "How quickly must an e-money token be redeemable and at what value?|49",
        "Must the custodian keep reserve funds on a segregated account in the issuer's name?|37",
      })
  void shouldFindTheArticleAPlainQuestionIsAbout(String words, String article) {
    // when
    var found = handler.search(new SearchQuery(words, List.of("mica"), 5));

    // then
    assertThat(found).extracting(result -> result.address().article()).contains(article);
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "What may back a payment stablecoin as reserves?|4",
        "Who counts as a digital asset service provider?|2",
        "May a foreign issuer offer payment stablecoins in the United States?|18",
      })
  void shouldFindOnlyUsLawWhenTheSearchIsLimitedToIt(String words, String section) {
    // when
    var found = handler.search(new SearchQuery(words, List.of("genius"), 5));

    // then
    assertThat(found)
        .hasSize(5)
        .allMatch(result -> result.pinpoint().startsWith("GENIUS Act § "))
        .extracting(result -> result.address().article())
        .contains(section);
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "Who may issue electronic payment instruments?|62-3",
        "What is an electronic payment instrument?|2",
        "What must an advertisement for cryptoasset exchange services say?|63-9-2",
      })
  void shouldFindOnlyJapaneseLawWhenTheSearchIsLimitedToIt(String words, String article) {
    // when
    var found = handler.search(new SearchQuery(words, List.of("psa"), 5));

    // then
    assertThat(found)
        .hasSize(5)
        .allMatch(result -> result.pinpoint().startsWith("Payment Services Act Art. "))
        .allMatch(result -> result.jurisdiction().equals("Japan"))
        .extracting(result -> result.address().article())
        .contains(article);
  }

  @Test
  void shouldFindAParagraphByTheMeaningOfTheLastRowOfItsLongTable() {
    // given
    var words =
        "In Article 108, item (i), type I funds transfer service is read as fund transfer"
            + " transactions in specified funds transfer services";

    // when
    var found = handler.search(new SearchQuery(words, List.of("psa"), 20));

    // then
    assertThat(found)
        .filteredOn(result -> result.address().toString().equals("psa:37-2(2)"))
        .singleElement()
        .satisfies(result -> {
          assertThat(result.meaningRank()).isNotNull();
          assertThat(result.text().lines().toList().getLast())
              .startsWith("| Article 108, item (i) |");
        });
  }

  @Test
  void shouldFindWhereTheGeniusActNamesItsOwnProvision() {
    // when
    var references = structure.into(ProvisionAddress.parse("genius:4(a)(1)(A)"));

    // then
    assertThat(references)
        .extracting(reference -> reference.from().toString())
        .contains("genius:4(a)(2)", "genius:16(c)(2)");
  }

  @Test
  void shouldFindWhereMicaNamesAnArticleOfTheDirective() {
    // when
    var references = structure.into(ProvisionAddress.parse("emd:12"));

    // then
    assertThat(references)
        .extracting(reference -> reference.from().toString())
        .contains("mica:50(1)");
  }

  @Test
  void shouldHaveTheLongestProvisionASearchCanFindThatThePageIsTestedWith() {
    // when
    var longest =
        dsl.fetchSingle(
                """
                SELECT address FROM regulation.provision
                WHERE embeddings IS NOT NULL ORDER BY length(text) DESC LIMIT 1
                """)
            .get("address", String.class);

    // then
    assertThat(longest).isEqualTo("genius:4(a)");
  }
}
