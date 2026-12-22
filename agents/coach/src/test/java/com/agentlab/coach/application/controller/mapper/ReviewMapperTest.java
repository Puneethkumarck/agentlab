package com.agentlab.coach.application.controller.mapper;

import static com.agentlab.coach.test.fixtures.AnswerFixtures.notReviewed;
import static com.agentlab.coach.test.fixtures.CourseFixtures.question;
import static com.agentlab.coach.test.fixtures.ReviewFixtures.review;
import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.api.model.AnswerResponse;
import com.agentlab.coach.api.model.NextQuestionResponse;
import com.agentlab.coach.api.model.NextQuestionResponse.AskedQuestionResponse;
import com.agentlab.coach.api.model.ReviewResponse;
import com.agentlab.coach.api.model.ReviewResponse.MadeResponse;
import com.agentlab.coach.domain.review.AnswerResult;
import com.agentlab.coach.domain.review.Asking;
import com.agentlab.coach.domain.review.MarkedAnswer;
import com.agentlab.coach.domain.review.MarkedAnswer.Made;
import com.agentlab.coach.domain.review.NextQuestion;
import com.agentlab.coach.domain.review.QuestionReviews;
import com.agentlab.coach.domain.review.Rating;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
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
  void shouldShowTheLastReviewWithItsKeyPointsAndWhenTheQuestionComesBack() {
    // given
    var runId = RunId.random();
    var reviewed =
        new AnswerResult.Reviewed(
            runId,
            new MarkedAnswer(List.of(new Made("One", "this")), List.of("Two", "Three")),
            true,
            new QuestionReviews(List.of(review("q", 1, Rating.AGAIN, Duration.ZERO))));

    // when
    var response = mapper.toResponse(reviewed);

    // then
    assertThat(response)
        .isEqualTo(
            AnswerResponse.builder()
                .outcome(RunOutcome.ANSWERED)
                .runId(runId.value())
                .review(
                    ReviewResponse.builder()
                        .question("q")
                        .asking(1)
                        .rating("AGAIN")
                        .withHint(true)
                        .made(List.of(new MadeResponse("One", "this")))
                        .missed(List.of("Two", "Three"))
                        .reviewedAt(MONDAY)
                        .dueAt(MONDAY.plus(Duration.ofMinutes(10)))
                        .build())
                .build());
  }

  @Test
  void shouldGiveTheCodeOfARunWithoutAReview() {
    // given
    var runId = RunId.random();

    // when
    var response =
        mapper.toResponse(new AnswerResult.NotReviewed(runId, RunOutcome.INVALID_ANSWER));

    // then
    assertThat(response)
        .isEqualTo(notReviewed(runId.value(), RunOutcome.INVALID_ANSWER, "AGL-COA-0001"));
  }
}
