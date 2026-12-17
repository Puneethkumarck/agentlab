package com.agentlab.fixtures.architecture.compliant.domain.exceptions;

public class QuestionRejectedException extends InternalException {

  private QuestionRejectedException(String message) {
    super(message);
  }

  public static QuestionRejectedException forQuestion(String question) {
    return new QuestionRejectedException("Rejected question " + question);
  }
}
