package com.agentlab.coach.domain.episode;

import com.agentlab.coach.domain.exceptions.InvalidRecallException;

public record RecallQuery(String words) {

  private static final int MAX_LENGTH = 300;

  public RecallQuery {
    words = words.strip();
    if (words.isEmpty() || words.length() > MAX_LENGTH) {
      throw InvalidRecallException.ofLength(words.length(), MAX_LENGTH);
    }
  }
}
