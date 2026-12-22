package com.agentlab.coach.application.controller.mapper;

import com.agentlab.coach.api.model.AnswerResponse;
import com.agentlab.coach.api.model.NextQuestionResponse;
import com.agentlab.coach.api.model.NextQuestionResponse.AskedQuestionResponse;
import com.agentlab.coach.api.model.ReviewResponse;
import com.agentlab.coach.application.controller.ErrorCodes;
import com.agentlab.coach.domain.review.AnswerResult;
import com.agentlab.coach.domain.review.Asking;
import com.agentlab.coach.domain.review.NextQuestion;
import com.agentlab.coach.domain.review.Review;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ReviewMapper {

  @Mapping(target = "id", source = "question.id")
  @Mapping(target = "text", source = "question.text")
  @Mapping(target = "asking", source = "number")
  AskedQuestionResponse toResponse(Asking asking);

  @Mapping(target = "question", source = "review.question")
  @Mapping(target = "asking", source = "review.number")
  @Mapping(target = "rating", source = "review.rating")
  @Mapping(target = "reviewedAt", source = "review.at")
  @Mapping(target = "dueAt", expression = "java(reviewed.reviews().dueAt())")
  @Mapping(target = "made", source = "reviewed.answer.made")
  @Mapping(target = "missed", source = "reviewed.answer.missed")
  ReviewResponse toResponse(AnswerResult.Reviewed reviewed, Review review);

  default AnswerResponse toResponse(AnswerResult result) {
    var response =
        AnswerResponse.builder()
            .outcome(result.outcome())
            .errorCode(ErrorCodes.CODES.of(result.outcome()).orElse(null))
            .runId(result.runId().value());
    return switch (result) {
      case AnswerResult.Reviewed reviewed ->
          response.review(toResponse(reviewed, reviewed.reviews().reviews().getLast())).build();
      case AnswerResult.NotReviewed notReviewed -> response.build();
    };
  }

  default NextQuestionResponse toResponse(NextQuestion next) {
    return switch (next) {
      case NextQuestion.Asked(var asking) -> new NextQuestionResponse(toResponse(asking), null);
      case NextQuestion.NothingDue(var nextDueAt) -> new NextQuestionResponse(null, nextDueAt);
    };
  }
}
