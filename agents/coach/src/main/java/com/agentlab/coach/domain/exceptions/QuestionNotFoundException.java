package com.agentlab.coach.domain.exceptions;

public final class QuestionNotFoundException extends RuntimeException {

  private QuestionNotFoundException(String message) {
    super(message);
  }

  public static QuestionNotFoundException of(String question) {
    return new QuestionNotFoundException("The course has no question " + question);
  }
}
