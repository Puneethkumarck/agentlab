package com.agentlab.regulation.test.eval;

import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.shopAct;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

class MentionTest {

  @Test
  void shouldFindEachPlaceTheTextNamesByNumberOrAsThis() {
    // given
    var act =
        shopAct(
            Map.of(
                "4(1)", "Under Article 5(1), point (a), and this Title:",
                "4(1)(b)", "see that Article and Annex V."));

    // when
    var mentions = Mention.allIn(act);

    // then
    assertThat(mentions)
        .containsExactly(
            new Mention("shop:4(1)", 6, "Article 5"),
            new Mention("shop:4(1)", 20, "point (a)"),
            new Mention("shop:4(1)", 35, "this Title"),
            new Mention("shop:4(1)(b)", 4, "that Article"),
            new Mention("shop:4(1)(b)", 21, "Annex V"));
  }

  @Test
  void shouldDrawTheSameMentionsForTheSameSeed() {
    // given
    var act = shopAct(Map.of("4(1)", "Articles 1, Article 2, Article 3, Article 4 and Article 5"));

    // when
    var drawn = Mention.draw(act, 7, 3);

    // then
    assertThat(drawn)
        .hasSize(3)
        .doesNotHaveDuplicates()
        .isSubsetOf(Mention.allIn(act))
        .isEqualTo(Mention.draw(act, 7, 3))
        .isNotEqualTo(Mention.draw(act, 8, 3));
  }
}
