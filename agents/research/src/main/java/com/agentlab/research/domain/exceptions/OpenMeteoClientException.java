package com.agentlab.research.domain.exceptions;

import org.jspecify.annotations.Nullable;

public class OpenMeteoClientException extends RuntimeException {

  private static final int MAX_REASON = 200;

  private OpenMeteoClientException(String message) {
    super(message);
  }

  public static OpenMeteoClientException of(String request, int status, @Nullable String reason) {
    var message = "Open-Meteo rejected the %s request with status %d".formatted(request, status);
    if (reason == null || reason.isBlank()) {
      return new OpenMeteoClientException(message);
    }
    var bounded = reason.length() > MAX_REASON ? reason.substring(0, MAX_REASON) : reason;
    return new OpenMeteoClientException(message + ": " + bounded.strip());
  }
}
