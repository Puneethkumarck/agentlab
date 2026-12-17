package com.agentlab.research.domain.exceptions;

public class WikipediaResponseException extends InternalException {

  private WikipediaResponseException(String message) {
    super(message);
  }

  public static WikipediaResponseException unexpectedResponse(String request, String reason) {
    return new WikipediaResponseException(
        "Wikipedia sent an unusable response to the %s request: %s".formatted(request, reason));
  }
}
