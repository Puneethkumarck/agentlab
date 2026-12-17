package com.agentlab.research.domain.exceptions;

public class OpenMeteoServerException extends InternalException {

  private OpenMeteoServerException(String message, Throwable cause) {
    super(message, cause);
  }

  public static OpenMeteoServerException of(String request, Throwable cause) {
    return new OpenMeteoServerException(
        "Open-Meteo is unavailable for the %s request".formatted(request), cause);
  }
}
