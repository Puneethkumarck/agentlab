package com.agentlab.newsdesk.domain.exceptions;

import java.time.LocalDate;

public class NewsDayNotReadyException extends RuntimeException {

  private NewsDayNotReadyException(String message) {
    super(message);
  }

  public static NewsDayNotReadyException on(LocalDate date) {
    return new NewsDayNotReadyException(
        "The news day %s is not ready yet; ask again later".formatted(date));
  }
}
