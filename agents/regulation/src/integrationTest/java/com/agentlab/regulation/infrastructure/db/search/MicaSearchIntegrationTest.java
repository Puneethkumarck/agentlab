package com.agentlab.regulation.infrastructure.db.search;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.RegulationIntegrationTest;
import com.agentlab.regulation.application.search.SearchHandler;
import com.agentlab.regulation.domain.search.SearchQuery;

import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

class MicaSearchIntegrationTest extends RegulationIntegrationTest {

  @DynamicPropertySource
  static void realActs(DynamicPropertyRegistry registry) {
    registry.add("regulation.corpus.directory", () -> "corpus");
  }

  @Autowired private SearchHandler handler;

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
}
