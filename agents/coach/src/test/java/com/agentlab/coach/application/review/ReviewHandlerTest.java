package com.agentlab.coach.application.review;

import static com.agentlab.coach.test.fixtures.CourseFixtures.kiteCourse;
import static com.agentlab.coach.test.fixtures.ReviewFixtures.review;
import static com.agentlab.coach.test.fixtures.SessionFixtures.ADA;
import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.agentlab.coach.domain.exceptions.QuestionAlreadyAnsweredException;
import com.agentlab.coach.domain.review.Asking;
import com.agentlab.coach.domain.review.NextQuestion;
import com.agentlab.coach.domain.review.QuestionReviews;
import com.agentlab.coach.domain.review.Rating;
import com.agentlab.coach.domain.review.ReviewRepository;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReviewHandlerTest {

  private static final Duration A_WEEK = Duration.ofDays(7);

  @Mock private ReviewRepository reviews;
  private ReviewHandler handler;

  @BeforeEach
  void aWeekAfterMonday() {
    handler =
        new ReviewHandler(kiteCourse(), reviews, Clock.fixed(MONDAY.plus(A_WEEK), ZoneOffset.UTC));
  }

  @Test
  void shouldGiveTheQuestionThatIsDue() {
    // given
    var sign = kiteCourse().concept("wind").questions().getFirst();
    given(reviews.all(ADA)).willReturn(List.of(review("wind-sign", 1, Rating.GOOD, Duration.ZERO)));

    // when
    var next = handler.next(ADA);

    // then
    assertThat(next).isEqualTo(new NextQuestion.Asked(new Asking("wind", sign, 2)));
  }

  @Test
  void shouldStoreAReviewAndGiveTheReviewsOfItsQuestion() {
    // given
    var first = review("wind-sign", 1, Rating.GOOD, Duration.ZERO);
    var other = review("wind-steady", 1, Rating.GOOD, Duration.ZERO);
    var second = review("wind-sign", 2, Rating.HARD, A_WEEK);
    given(reviews.allToAnswer(ADA)).willReturn(List.of(first, other));
    given(reviews.add(second)).willReturn(true);

    // when
    var reviewed = handler.answer(ADA, "wind-sign", 2, Rating.HARD);

    // then
    assertThat(reviewed).isEqualTo(new QuestionReviews(List.of(first, second)));
  }

  @Test
  void shouldRefuseTheSecondOfTwoAnswersAtOnce() {
    // given
    given(reviews.allToAnswer(ADA)).willReturn(List.of());
    given(reviews.add(review("wind-sign", 1, Rating.GOOD, A_WEEK))).willReturn(false);

    // when / then
    assertThatThrownBy(() -> handler.answer(ADA, "wind-sign", 1, Rating.GOOD))
        .isInstanceOf(QuestionAlreadyAnsweredException.class)
        .hasMessage("Asking 1 of the question wind-sign has its answer already");
  }
}
