package com.agentlab.regulation.test.eval;

import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.shopAct;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.ActFormat;

import java.util.Map;
import java.util.stream.LongStream;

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
  void shouldFindEachPlaceAJapaneseActNamesByNumberOrByPosition() {
    // given
    var shop =
        shopAct(
            Map.of(
                "4(1)",
                "Article 5-2, paragraph (1), item (ii) of the preceding two paragraphs, this Chapter,",
                "4(1)(b)",
                "the following items: that Article, the following item and Chapter VIII."));
    var details = shop.details().toBuilder().format(ActFormat.JAPANESE_ACT_IN_ENGLISH).build();
    var act = new Act(details, shop.provisions(), shop.structure());

    // when
    var mentions = Mention.allIn(act);

    // then
    assertThat(mentions)
        .containsExactly(
            new Mention("shop:4(1)", 0, "Article 5-2"),
            new Mention("shop:4(1)", 13, "paragraph (1)"),
            new Mention("shop:4(1)", 28, "item (ii)"),
            new Mention("shop:4(1)", 45, "preceding two paragraphs"),
            new Mention("shop:4(1)", 71, "this Chapter"),
            new Mention("shop:4(1)(b)", 21, "that Article"),
            new Mention("shop:4(1)(b)", 39, "following item"),
            new Mention("shop:4(1)(b)", 58, "Chapter VIII"));
  }

  @Test
  void shouldDrawTheSameMentionsForTheSameSeed() {
    // given
    var act = shopAct(Map.of("4(1)", "Articles 1, Article 2, Article 3, Article 4 and Article 5"));

    // when
    var draws = LongStream.of(7, 7, 8).mapToObj(seed -> Mention.draw(act, seed, 3)).toList();

    // then
    assertThat(draws.getFirst()).hasSize(3).doesNotHaveDuplicates().isEqualTo(draws.get(1));
    assertThat(draws.getLast()).isNotEqualTo(draws.getFirst());
  }
}
