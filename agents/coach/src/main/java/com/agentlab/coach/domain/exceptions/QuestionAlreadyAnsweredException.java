package com.agentlab.coach.domain.exceptions;

public final class QuestionAlreadyAnsweredException extends RuntimeException {

  private QuestionAlreadyAnsweredException(String message) {
    super(message);
  }

  public static QuestionAlreadyAnsweredException of(String question, int asking) {
    return new QuestionAlreadyAnsweredException(
        "Asking %d of the question %s has its answer already".formatted(asking, question));
  }
}
