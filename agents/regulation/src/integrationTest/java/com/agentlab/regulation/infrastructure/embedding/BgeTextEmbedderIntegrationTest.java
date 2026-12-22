package com.agentlab.regulation.infrastructure.embedding;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.RegulationIntegrationTest;
import com.agentlab.regulation.domain.search.Embedding;
import com.agentlab.regulation.domain.search.TextEmbedder;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

class BgeTextEmbedderIntegrationTest extends RegulationIntegrationTest {

  @Autowired private TextEmbedder embedder;

  @Test
  void shouldGiveEachTextItsVectorInOrder() {
    // when
    var together = embedder.embedProvisions(List.of("oil", "wick"));

    // then
    assertThat(together)
        .containsExactly(
            embedder.embedProvisions(List.of("oil")).getFirst(),
            embedder.embedProvisions(List.of("wick")).getFirst());
    assertThat(together).extracting(Embedding::values).allMatch(values -> values.size() == 384);
  }

  @Test
  void shouldPutTheQueryPrefixInFrontOfSearchesOnly() {
    // given
    var prefixed =
        embedder.embedProvisions(
            List.of("Represent this sentence for searching relevant passages: oil"));

    // when
    var search = embedder.embedSearch("oil");

    // then
    assertThat(search).isEqualTo(prefixed.getFirst());
    assertThat(search).isNotEqualTo(embedder.embedProvisions(List.of("oil")).getFirst());
  }

  @ParameterizedTest
  @CsvSource({"510,true", "511,false"})
  void shouldSayWhetherTheModelReadsATextWhole(int words, boolean expected) {
    // given
    var text = "oil ".repeat(words);

    // when
    var fits = embedder.fits(text);

    // then
    assertThat(fits).isEqualTo(expected);
  }

  @Test
  void shouldNameItsModelByTheHashOfTheFile() {
    // when
    var version = embedder.version();

    // then
    assertThat(version).matches("[0-9a-f]{64}");
  }
}
