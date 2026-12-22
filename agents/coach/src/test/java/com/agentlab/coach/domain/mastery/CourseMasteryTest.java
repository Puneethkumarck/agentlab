package com.agentlab.coach.domain.mastery;

import static com.agentlab.coach.test.fixtures.CourseFixtures.concept;
import static com.agentlab.coach.test.fixtures.ReviewFixtures.review;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.domain.course.Concept;
import com.agentlab.coach.domain.course.Course;
import com.agentlab.coach.domain.review.Rating;
import com.agentlab.coach.domain.review.Review;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;

class CourseMasteryTest {

  private static final Concept BASE = concept("base");
  private static final Concept MIDDLE = concept("middle", "base");
  private static final Concept TOP = concept("top", "middle");
  private static final Concept OTHER = concept("other");
  private static final Course COURSE = new Course("A course", List.of(BASE, MIDDLE, TOP, OTHER));
  private static final Review BASE_GOOD = review("base-q", 1, Rating.GOOD, Duration.ZERO);
  private static final Review BASE_GOOD_AGAIN =
      review("base-q", 2, Rating.GOOD, Duration.ofDays(5));
  private static final Review MIDDLE_GOOD = review("middle-q", 1, Rating.GOOD, Duration.ofDays(6));
  private static final Review MIDDLE_GOOD_AGAIN =
      review("middle-q", 2, Rating.GOOD, Duration.ofDays(12));

  @Test
  void shouldLetAConceptWaitUntilWhatItNeedsIsMastered() {
    // when
    var mastery = new CourseMastery(COURSE, List.of(BASE_GOOD));

    // then
    assertThat(mastery.state(BASE)).isEqualTo(ConceptState.READY);
    assertThat(mastery.state(MIDDLE)).isEqualTo(ConceptState.WAITING);
    assertThat(mastery.waitsFor(MIDDLE)).containsExactly("base");
    assertThat(mastery.ready()).containsExactly(BASE, OTHER);
  }

  @Test
  void shouldOpenAConceptWhenWhatItNeedsIsMastered() {
    // when
    var mastery = new CourseMastery(COURSE, List.of(BASE_GOOD_AGAIN, BASE_GOOD));

    // then
    assertThat(mastery.state(BASE)).isEqualTo(ConceptState.MASTERED);
    assertThat(mastery.state(MIDDLE)).isEqualTo(ConceptState.READY);
    assertThat(mastery.waitsFor(MIDDLE)).isEmpty();
    assertThat(mastery.ready()).containsExactly(MIDDLE, OTHER);
  }

  @Test
  void shouldPutAConceptLaterWhenAnIndirectPrerequisiteWasForgotten() {
    // given
    var forgotten = review("base-q", 3, Rating.AGAIN, Duration.ofDays(20));

    // when
    var mastery =
        new CourseMastery(
            COURSE, List.of(BASE_GOOD, BASE_GOOD_AGAIN, MIDDLE_GOOD, MIDDLE_GOOD_AGAIN, forgotten));

    // then
    assertThat(mastery.ready()).containsExactly(BASE, OTHER, TOP);
  }

  @Test
  void shouldRememberThatAConceptWasOpenWhenItsPrerequisiteIsForgotten() {
    // given
    var forgotten = review("base-q", 3, Rating.AGAIN, Duration.ofDays(20));

    // when
    var mastery = new CourseMastery(COURSE, List.of(BASE_GOOD, BASE_GOOD_AGAIN, forgotten));

    // then
    assertThat(mastery.state(MIDDLE)).isEqualTo(ConceptState.WAITING);
    assertThat(mastery.wasOpenedOnce(MIDDLE)).isTrue();
    assertThat(mastery.wasOpenedOnce(TOP)).isFalse();
  }

  @Test
  void shouldTraceTheReviewsOfAConceptInTheOrderOfTheirTime() {
    // given
    var forgotten = BASE_GOOD.toBuilder().rating(Rating.AGAIN).build();

    // when
    var mastery = new CourseMastery(COURSE, List.of(BASE_GOOD_AGAIN, forgotten));

    // then
    assertThat(mastery.of(BASE))
        .isEqualTo(KnowledgeTracing.mastery(List.of(Rating.AGAIN, Rating.GOOD)));
  }
}
