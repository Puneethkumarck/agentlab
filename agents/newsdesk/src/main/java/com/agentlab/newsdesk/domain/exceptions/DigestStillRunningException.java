package com.agentlab.newsdesk.domain.exceptions;

import java.time.LocalDate;

public class DigestStillRunningException extends RuntimeException {

  private DigestStillRunningException(String message, Throwable cause) {
    super(message, cause);
  }

  public static DigestStillRunningException on(LocalDate date, Throwable cause) {
    return new DigestStillRunningException(
        "The same digest of %s is still running; ask again later".formatted(date), cause);
  }
}
