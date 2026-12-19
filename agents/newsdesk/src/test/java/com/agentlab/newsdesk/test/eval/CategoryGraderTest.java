package com.agentlab.newsdesk.test.eval;

import static com.agentlab.newsdesk.test.fixtures.EvalFixtures.DAY;
import static com.agentlab.newsdesk.test.fixtures.EvalFixtures.NOTHING_FOUND;
import static com.agentlab.newsdesk.test.fixtures.EvalFixtures.digestOf;
import static com.agentlab.newsdesk.test.fixtures.EvalFixtures.labelled;
import static com.agentlab.newsdesk.test.fixtures.EvalFixtures.storyIn;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.domain.digest.Category;

import java.util.Map;

import org.junit.jupiter.api.Test;

class CategoryGraderTest {

  private static final CategoryGrader GRADER =
      new CategoryGrader(labelled("y market", "y regulation", "y none", "n"));

  @Test
  void shouldShareOutTheCitedItemsWhoseStoryCarriesTheLabelledCategory() {
    // given
    var run = digestOf(storyIn(Category.MARKET, 1), storyIn(Category.BUSINESS, 2));

    // when
    var metrics = GRADER.metrics(DAY, run);

    // then
    assertThat(metrics).isEqualTo(Map.of(CategoryGrader.ACCURACY, 0.5));
  }

  @Test
  void shouldLeaveOutItemsLabelledNoneOrOutOfScope() {
    // when
    var metrics = GRADER.metrics(DAY, digestOf(storyIn(Category.MARKET, 1, 3, 4)));

    // then
    assertThat(metrics).isEqualTo(Map.of(CategoryGrader.ACCURACY, 1.0));
  }

  @Test
  void shouldCountAnItemOnceWhenOneOfItsStoriesCarriesTheCategory() {
    // given
    var run = digestOf(storyIn(Category.BUSINESS, 1), storyIn(Category.MARKET, 1));

    // when
    var metrics = GRADER.metrics(DAY, run);

    // then
    assertThat(metrics).isEqualTo(Map.of(CategoryGrader.ACCURACY, 1.0));
  }

  @Test
  void shouldMeasureNothingWithoutACitedItemThatHasACategory() {
    // when
    var metrics = GRADER.metrics(DAY, digestOf(storyIn(Category.MARKET, 3)));

    // then
    assertThat(metrics).isEmpty();
  }

  @Test
  void shouldMeasureNothingWithoutADigest() {
    // when
    var metrics = GRADER.metrics(DAY, NOTHING_FOUND);

    // then
    assertThat(metrics).isEmpty();
  }

  @Test
  void shouldNeverFailADay() {
    // when
    var failure = GRADER.failure(DAY, digestOf(storyIn(Category.BUSINESS, 1, 2)));

    // then
    assertThat(failure).isEmpty();
  }
}
