package com.agentlab.regulation.infrastructure.corpus;

import static com.agentlab.regulation.test.fixtures.EuActFixtures.article;
import static com.agentlab.regulation.test.fixtures.EuActFixtures.division;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.regulation.domain.corpus.Division;
import com.agentlab.regulation.domain.exceptions.ActMalformedException;

import java.util.List;

import org.junit.jupiter.api.Test;

class EuDivisionParserTest {

  private final EuDivisionParser parser = new EuDivisionParser();

  @Test
  void shouldReadTitlesAndChaptersWithTheArticlesInEach() {
    // given
    var act =
        division("tis_I", "TITLE I", "GENERAL", article("1", ""))
            + division(
                "tis_II",
                "TITLE II",
                "SHOPS",
                division(
                        "tis_II.cpt_1",
                        "CHAPTER 1",
                        "Keepers",
                        article("2", "") + article("2a", ""))
                    + division("tis_II.cpt_2", "CHAPTER 2", "Stock", article("3", "")));

    // when
    var divisions = parser.parse("shop", act);

    // then
    assertThat(divisions)
        .containsExactly(
            new Division("shop", "Title I", "GENERAL", List.of("1")),
            new Division("shop", "Title II", "SHOPS", List.of("2", "2a", "3")),
            new Division("shop", "Title II, Chapter 1", "Keepers", List.of("2", "2a")),
            new Division("shop", "Title II, Chapter 2", "Stock", List.of("3")));
  }

  @Test
  void shouldReadAnActWithoutDivisions() {
    // when
    var divisions = parser.parse("shop", article("1", ""));

    // then
    assertThat(divisions).isEmpty();
  }

  @Test
  void shouldRefuseADivisionItCannotName() {
    // when
    var thrown =
        catchThrowable(() -> parser.parse("shop", division("tis_I", "PART 1", "GENERAL", "")));

    // then
    assertThat(thrown)
        .isInstanceOf(ActMalformedException.class)
        .hasMessageContaining("shop")
        .hasMessageContaining("tis_I");
  }
}
