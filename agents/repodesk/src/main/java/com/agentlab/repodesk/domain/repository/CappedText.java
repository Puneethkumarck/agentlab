package com.agentlab.repodesk.domain.repository;

public record CappedText(String text, int fullLength, boolean cut) {

  public static CappedText of(String text, int cap) {
    if (text.length() <= cap) {
      return new CappedText(text, text.length(), false);
    }
    var end = Character.isHighSurrogate(text.charAt(cap - 1)) ? cap - 1 : cap;
    return new CappedText(text.substring(0, end), text.length(), true);
  }

  public static CappedText endOf(String text, int cap) {
    if (text.length() <= cap) {
      return new CappedText(text, text.length(), false);
    }
    var kept = text.substring(text.length() - cap);
    return new CappedText(kept.substring(kept.indexOf('\n') + 1), text.length(), true);
  }
}
