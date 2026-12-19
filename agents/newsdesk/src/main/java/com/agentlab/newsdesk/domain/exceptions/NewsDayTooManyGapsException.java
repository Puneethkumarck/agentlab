package com.agentlab.newsdesk.domain.exceptions;

import java.time.LocalDate;
import java.util.List;

public class NewsDayTooManyGapsException extends RuntimeException {

  private final List<String> feeds;

  private NewsDayTooManyGapsException(String message, List<String> feeds) {
    super(message);
    this.feeds = List.copyOf(feeds);
  }

  public static NewsDayTooManyGapsException on(LocalDate date, List<String> feeds) {
    return new NewsDayTooManyGapsException(
        "The news day %s has a gap in more than the allowed share of its feeds".formatted(date),
        feeds);
  }

  public List<String> feeds() {
    return feeds;
  }
}
