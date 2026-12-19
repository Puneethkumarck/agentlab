package com.agentlab.repodesk.domain.repository;

import java.util.function.ToIntFunction;

public record CappedText(String text, int fullLength, boolean cut) {

  @FunctionalInterface
  public interface Cut {
    CappedText to(String text, int cap);
  }

  public static CappedText of(String text, int cap) {
    if (text.length() <= cap) {
      return new CappedText(text, text.length(), false);
    }
    var end = Character.isHighSurrogate(text.charAt(cap - 1)) ? cap - 1 : cap;
    return new CappedText(text.substring(0, end), text.length(), true);
  }

  public static CappedText fitted(String text, int maxSize, ToIntFunction<Object> size, Cut cut) {
    var capped = cut.to(text, maxSize);
    while (size.applyAsInt(capped.text()) > maxSize && capped.text().length() > 1) {
      var length = capped.text().length();
      var shorter = (long) length * maxSize / size.applyAsInt(capped.text());
      capped = cut.to(text, (int) Math.max(1, Math.min(shorter, length - 1L)));
    }
    return capped;
  }

  public static CappedText endOf(String text, int cap) {
    if (text.length() <= cap) {
      return new CappedText(text, text.length(), false);
    }
    var kept = text.substring(text.length() - cap);
    return new CappedText(kept.substring(kept.indexOf('\n') + 1), text.length(), true);
  }
}
