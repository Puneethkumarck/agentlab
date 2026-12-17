package com.agentlab.fixtures.architecture.exceptionoutside.domain;

public class QuestionRejectedException extends RuntimeException {

  public QuestionRejectedException(String message) {
    super(message);
  }
}
