package com.agentlab.research.domain.exceptions;

public class OpenMeteoClientException extends RuntimeException {

  private OpenMeteoClientException(String message) {
    super(message);
  }

  public static OpenMeteoClientException of(String request, int status) {
    return new OpenMeteoClientException(
        "Open-Meteo rejected the %s request with status %d".formatted(request, status));
  }
}
