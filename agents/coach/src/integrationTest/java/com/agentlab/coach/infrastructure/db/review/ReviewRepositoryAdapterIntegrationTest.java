package com.agentlab.coach.infrastructure.db.review;

import static com.agentlab.coach.test.fixtures.ReviewFixtures.review;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.CoachIntegrationTest;
import com.agentlab.coach.domain.review.Rating;
import com.agentlab.coach.domain.review.Review;
import com.agentlab.coach.domain.review.ReviewRepository;
import com.agentlab.coach.domain.session.Learner;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class ReviewRepositoryAdapterIntegrationTest extends CoachIntegrationTest {

  @Autowired private ReviewRepository reviews;

  private final Learner learner = new Learner("learner-" + UUID.randomUUID());
  private final Review first =
      review("wind-sign", 1, Rating.GOOD, Duration.ofNanos(1_000)).toBuilder()
          .learner(learner)
          .build();

  @Test
  void shouldReadWhatWasStoredInTheOrderOfTheReviews() {
    // given
    var second = first.toBuilder().number(2).rating(Rating.AGAIN).build();
    reviews.add(second);
    reviews.add(first);

    // when
    var read = reviews.all(learner);

    // then
    assertThat(read).containsExactly(first, second);
  }

  @Test
  void shouldKeepTheFirstOfTwoAnswersToOneAsking() {
    // given
    reviews.add(first);

    // when
    var added = reviews.add(first.toBuilder().rating(Rating.AGAIN).build());

    // then
    assertThat(added).isFalse();
    assertThat(reviews.all(learner)).containsExactly(first);
  }

  @Test
  void shouldDeleteTheReviewsOfOneLearner() {
    // given
    var other = new Learner("learner-" + UUID.randomUUID());
    var othersReview = first.toBuilder().learner(other).build();
    reviews.add(first);
    reviews.add(othersReview);

    // when
    reviews.deleteAll(learner);

    // then
    assertThat(reviews.all(learner)).isEmpty();
    assertThat(reviews.all(other)).containsExactly(othersReview);
  }
}
