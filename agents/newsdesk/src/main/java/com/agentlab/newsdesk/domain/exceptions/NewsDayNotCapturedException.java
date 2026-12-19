package com.agentlab.newsdesk.domain.exceptions;

import java.time.LocalDate;

public class NewsDayNotCapturedException extends RuntimeException {

  private NewsDayNotCapturedException(String message) {
    super(message);
  }

  public static NewsDayNotCapturedException on(LocalDate date) {
    return new NewsDayNotCapturedException("The news day %s was not captured".formatted(date));
  }
}
