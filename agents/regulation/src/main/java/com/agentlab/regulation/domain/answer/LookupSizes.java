package com.agentlab.regulation.domain.answer;

public record LookupSizes(int resultMaxChars, int results, int shortenedChars) {

  public LookupSizes {
    if (results < 1 || shortenedChars < 1 || resultMaxChars < shortenedChars) {
      throw new IllegalArgumentException(
          "A lookup needs at least 1 result and 1 character, and a shortened text no longer than a"
              + " whole result");
    }
  }
}
