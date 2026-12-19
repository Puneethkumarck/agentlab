package com.agentlab.newsdesk.domain.label;

import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.dayOf;
import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.sheet;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.domain.digest.Category;
import com.agentlab.newsdesk.domain.label.LabelComparison.Pair;
import com.agentlab.newsdesk.domain.label.LabelComparison.Share;

import java.util.List;

import org.junit.jupiter.api.Test;

class LabelComparisonTest {

  @Test
  void shouldCountMarksAndCategoriesAndListWhatDiffers() {
    // given
    var day = dayOf(10);
    var first = sheet("y market", "y none", "y business", "n", "n", "n", "n", "n", "n", "n");
    var second =
        sheet("y market", "y none", "y market", "y regulation", "n", "n", "n", "n", "n", "n");

    // when
    var comparison = LabelComparison.of(day, first.labels(), second.labels());

    // then
    assertThat(comparison)
        .isEqualTo(
            new LabelComparison(
                new Share(9, 10),
                new Share(3, 4),
                new Share(2, 3),
                List.of(
                    new Pair(
                        day.items().get(2),
                        new Label(true, Category.BUSINESS),
                        new Label(true, Category.MARKET)),
                    new Pair(
                        day.items().get(3),
                        new Label(false, null),
                        new Label(true, Category.REGULATION)))));
  }

  @Test
  void shouldCountNoItemsWhenNothingIsInScope() {
    // given
    var labels = sheet("n", "n").labels();

    // when
    var comparison = LabelComparison.of(dayOf(2), labels, labels);

    // then
    assertThat(comparison)
        .isEqualTo(
            new LabelComparison(new Share(2, 2), new Share(0, 0), new Share(0, 0), List.of()));
  }
}
