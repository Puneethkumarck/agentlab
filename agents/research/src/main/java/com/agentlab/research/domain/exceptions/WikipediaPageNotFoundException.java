package com.agentlab.research.domain.exceptions;

public class WikipediaPageNotFoundException extends RuntimeException {

  private WikipediaPageNotFoundException(String message) {
    super(message);
  }

  public static WikipediaPageNotFoundException forTitle(String title) {
    return new WikipediaPageNotFoundException("English Wikipedia has no page titled " + title);
  }
}
