package com.agentlab.coach.application.controller.mapper;

import com.agentlab.coach.api.model.AnswerQuestionRequest.OwnRating;
import com.agentlab.coach.api.model.NextQuestionResponse;
import com.agentlab.coach.api.model.NextQuestionResponse.AskedQuestionResponse;
import com.agentlab.coach.api.model.ReviewResponse;
import com.agentlab.coach.domain.review.Asking;
import com.agentlab.coach.domain.review.NextQuestion;
import com.agentlab.coach.domain.review.QuestionReviews;
import com.agentlab.coach.domain.review.Rating;
import com.agentlab.coach.domain.review.Review;

import java.time.Instant;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ReviewMapper {

  Rating toDomain(OwnRating rating);

  @Mapping(target = "id", source = "question.id")
  @Mapping(target = "text", source = "question.text")
  @Mapping(target = "asking", source = "number")
  AskedQuestionResponse toResponse(Asking asking);

  @Mapping(target = "asking", source = "review.number")
  @Mapping(target = "reviewedAt", source = "review.at")
  ReviewResponse toResponse(Review review, Instant dueAt);

  default ReviewResponse toResponse(QuestionReviews reviews) {
    return toResponse(reviews.reviews().getLast(), reviews.dueAt());
  }

  default NextQuestionResponse toResponse(NextQuestion next) {
    return switch (next) {
      case NextQuestion.Asked(var asking) -> new NextQuestionResponse(toResponse(asking), null);
      case NextQuestion.NothingDue(var nextDueAt) -> new NextQuestionResponse(null, nextDueAt);
    };
  }
}
