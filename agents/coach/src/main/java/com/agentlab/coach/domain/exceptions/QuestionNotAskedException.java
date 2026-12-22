package com.agentlab.coach.domain.exceptions;

public final class QuestionNotAskedException extends RuntimeException {

  private QuestionNotAskedException(String message) {
    super(message);
  }

  public static QuestionNotAskedException of(String question, int asking) {
    return new QuestionNotAskedException(
        "Asking %d of the question %s is answered already, or it is not to be asked now"
            .formatted(asking, question));
  }
}
