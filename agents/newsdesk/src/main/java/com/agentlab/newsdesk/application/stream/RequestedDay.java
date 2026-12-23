package com.agentlab.newsdesk.application.stream;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

sealed interface RequestedDay {

  record Newest() implements RequestedDay {}

  record On(LocalDate day) implements RequestedDay {}

  record Unreadable() implements RequestedDay {}

  static RequestedDay in(String text) {
    if (text.isBlank()) {
      return new Newest();
    }
    try {
      return new On(LocalDate.parse(text.strip()));
    } catch (DateTimeParseException _) {
      return new Unreadable();
    }
  }
}
