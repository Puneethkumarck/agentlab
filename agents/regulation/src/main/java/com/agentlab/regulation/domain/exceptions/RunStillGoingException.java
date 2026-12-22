package com.agentlab.regulation.domain.exceptions;

public class RunStillGoingException extends RuntimeException {

  private RunStillGoingException(String message) {
    super(message);
  }

  public static RunStillGoingException of() {
    return new RunStillGoingException(
        "A run with this savedRunId is still going; send it again once that run has ended");
  }
}
