package com.agentlab.regulation.domain.exceptions;

public class SearchTooLongException extends RuntimeException {

  private SearchTooLongException(String message) {
    super(message);
  }

  public static SearchTooLongException forTheModel() {
    return new SearchTooLongException("The search is longer than the embedding model reads");
  }
}
