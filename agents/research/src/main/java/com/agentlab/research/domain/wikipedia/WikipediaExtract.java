package com.agentlab.research.domain.wikipedia;

public record WikipediaExtract(String text, boolean truncated) {

  private static final String PARAGRAPH = "\n\n";

  public static WikipediaExtract bounded(String text, int maxChars) {
    if (maxChars < 1) {
      throw new IllegalArgumentException("maxChars must be positive: " + maxChars);
    }
    if (text.length() <= maxChars) {
      return new WikipediaExtract(text, false);
    }
    var window = text.substring(0, maxChars);
    var floor = maxChars / 2;
    var cut = window.lastIndexOf(PARAGRAPH);
    if (cut < floor) {
      cut = lastSentenceEnd(window);
    }
    if (cut < floor) {
      cut = lastSpace(window);
    }
    if (cut < floor) {
      cut = Character.isHighSurrogate(window.charAt(maxChars - 1)) ? maxChars - 1 : maxChars;
    }
    return new WikipediaExtract(window.substring(0, cut).strip(), true);
  }

  private static int lastSentenceEnd(String window) {
    for (var i = window.length() - 1; i > 0; i--) {
      var c = window.charAt(i - 1);
      if ((c == '.' || c == '!' || c == '?') && Character.isWhitespace(window.charAt(i))) {
        return i;
      }
    }
    return -1;
  }

  private static int lastSpace(String window) {
    for (var i = window.length() - 1; i > 0; i--) {
      if (Character.isWhitespace(window.charAt(i))) {
        return i;
      }
    }
    return -1;
  }
}
