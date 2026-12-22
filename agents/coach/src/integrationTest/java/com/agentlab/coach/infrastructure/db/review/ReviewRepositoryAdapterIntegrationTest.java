package com.agentlab.coach.infrastructure.db.review;

import static com.agentlab.coach.test.fixtures.ReviewFixtures.review;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.coach.CoachIntegrationTest;
import com.agentlab.coach.application.memory.MemoryHandler;
import com.agentlab.coach.domain.review.OpenAsking;
import com.agentlab.coach.domain.review.Rating;
import com.agentlab.coach.domain.review.Review;
import com.agentlab.coach.domain.review.ReviewRepository;
import com.agentlab.coach.domain.session.Learner;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

class ReviewRepositoryAdapterIntegrationTest extends CoachIntegrationTest {

  @Autowired private ReviewRepository reviews;
  @Autowired private MemoryHandler handler;
  @Autowired private TransactionTemplate transactions;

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
  void shouldLetADeletionWaitForAnAnswerThatIsBeingStored() {
    try (var threads = Executors.newVirtualThreadPerTaskExecutor()) {
      // when
      var beforeTheAnswerIsStored =
          transactions.execute(status -> {
            reviews.allToAnswer(learner);
            reviews.add(first);
            var deletion = threads.submit(() -> handler.deleteEverything(learner));
            return catchThrowable(() -> deletion.get(500, TimeUnit.MILLISECONDS));
          });

      // then
      assertThat(beforeTheAnswerIsStored).isInstanceOf(TimeoutException.class);
    }
    assertThat(reviews.all(learner)).isEmpty();
  }

  @Test
  void shouldFindNoAskingThatNobodyTookUp() {
    // given
    reviews.open(learner, "wind-sign", 1);

    // when
    var opened = reviews.opened(learner, "wind-sign", 2);

    // then
    assertThat(opened).isEmpty();
  }

  @Test
  void shouldKeepThatTheHintWasShownWhenTheAnswerArrives() {
    // given
    reviews.showHint(learner, "wind-sign", 1);
    var withHint = reviews.opened(learner, "wind-sign", 1).orElseThrow();

    // when
    var opened = reviews.open(learner, "wind-sign", 1);

    // then
    assertThat(opened).isEqualTo(new OpenAsking(withHint.id(), true));
  }

  @Test
  void shouldRecordAHintThatIsShownWhileTheAnswerIsMarked() {
    // given
    var opened = reviews.open(learner, "wind-sign", 1);

    // when
    reviews.showHint(learner, "wind-sign", 1);

    // then
    assertThat(reviews.opened(learner, "wind-sign", 1)).contains(new OpenAsking(opened.id(), true));
  }

  @Test
  void shouldGiveAnAskingAnotherIdAfterADeletion() {
    // given
    var before = reviews.open(learner, "wind-sign", 1);
    reviews.deleteAll(learner);

    // when
    var after = reviews.open(learner, "wind-sign", 1);

    // then
    assertThat(after.id()).isNotEqualTo(before.id());
  }

  @Test
  void shouldDeleteTheAskingsOfOneLearner() {
    // given
    var other = new Learner("learner-" + UUID.randomUUID());
    reviews.open(learner, "wind-sign", 1);
    var others = reviews.open(other, "wind-sign", 1);

    // when
    reviews.deleteAll(learner);

    // then
    assertThat(reviews.opened(learner, "wind-sign", 1)).isEmpty();
    assertThat(reviews.opened(other, "wind-sign", 1)).contains(others);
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
