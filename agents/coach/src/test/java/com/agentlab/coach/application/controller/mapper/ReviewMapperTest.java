package com.agentlab.coach.application.controller.mapper;

import static com.agentlab.coach.test.fixtures.CourseFixtures.question;
import static com.agentlab.coach.test.fixtures.ReviewFixtures.review;
import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.api.model.AnswerQuestionRequest.OwnRating;
import com.agentlab.coach.api.model.NextQuestionResponse;
import com.agentlab.coach.api.model.NextQuestionResponse.AskedQuestionResponse;
import com.agentlab.coach.api.model.ReviewResponse;
import com.agentlab.coach.domain.review.Asking;
import com.agentlab.coach.domain.review.NextQuestion;
import com.agentlab.coach.domain.review.QuestionReviews;
import com.agentlab.coach.domain.review.Rating;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mapstruct.factory.Mappers;

class ReviewMapperTest {

  private final ReviewMapper mapper = Mappers.getMapper(ReviewMapper.class);

  @Test
  void shouldShowAQuestionWithoutItsAnswer() {
    // when
    var response = mapper.toResponse(new NextQuestion.Asked(new Asking("wind", question("q"), 2)));

    // then
    assertThat(response)
        .isEqualTo(
            new NextQuestionResponse(new AskedQuestionResponse("q", "wind", "Text of q", 2), null));
  }

  @Test
  void shouldSayWhenTheNextQuestionIsDue() {
    // when
    var response = mapper.toResponse(new NextQuestion.NothingDue(MONDAY));

    // then
    assertThat(response).isEqualTo(new NextQuestionResponse(null, MONDAY));
  }

  @Test
  void shouldShowTheLastReviewAndWhenTheQuestionComesBack() {
    // given
    var reviews = new QuestionReviews(List.of(review("q", 1, Rating.AGAIN, Duration.ZERO)));

    // when
    var response = mapper.toResponse(reviews);

    // then
    assertThat(response)
        .isEqualTo(
            ReviewResponse.builder()
                .question("q")
                .asking(1)
                .rating("AGAIN")
                .reviewedAt(MONDAY)
                .dueAt(MONDAY.plus(Duration.ofMinutes(10)))
                .build());
  }

  @ParameterizedTest
  @EnumSource(OwnRating.class)
  void shouldTakeTheRatingOfTheSameName(OwnRating rating) {
    // when
    var domain = mapper.toDomain(rating);

    // then
    assertThat(domain).hasToString(rating.name());
  }
}
