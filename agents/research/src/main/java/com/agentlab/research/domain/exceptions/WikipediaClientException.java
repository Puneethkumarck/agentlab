package com.agentlab.research.domain.exceptions;

public class WikipediaClientException extends RuntimeException {

  private WikipediaClientException(String message) {
    super(message);
  }

  public static WikipediaClientException of(String request, int status) {
    return new WikipediaClientException(
        "Wikipedia rejected the %s request with status %d".formatted(request, status));
  }
}
