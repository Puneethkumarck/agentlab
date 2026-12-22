package com.agentlab.coach.api.model;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AnswerQuestionRequest(@Min(1) int asking, @NotNull OwnRating rating) {

  public enum OwnRating {
    AGAIN,
    HARD,
    GOOD
  }
}
