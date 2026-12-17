package com.agentlab.research.domain.exceptions;

public class WikipediaServerException extends InternalException {

  private WikipediaServerException(String message, Throwable cause) {
    super(message, cause);
  }

  public static WikipediaServerException of(String request, Throwable cause) {
    return new WikipediaServerException(
        "Wikipedia is unavailable for the %s request".formatted(request), cause);
  }
}
