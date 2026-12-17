package com.agentlab.research.domain.exceptions;

public class OpenMeteoResponseException extends InternalException {

  private OpenMeteoResponseException(String message) {
    super(message);
  }

  public static OpenMeteoResponseException unexpectedResponse(String request, String reason) {
    return new OpenMeteoResponseException(
        "Open-Meteo sent an unusable response to the %s request: %s".formatted(request, reason));
  }
}
