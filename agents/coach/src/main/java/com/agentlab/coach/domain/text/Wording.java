package com.agentlab.coach.domain.text;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.Locale;
import java.util.regex.Pattern;

@NoArgsConstructor(access = PRIVATE)
public final class Wording {

  private static final Pattern A_WORD = Pattern.compile("[\\p{L}\\p{N}]");

  public static boolean contains(String text, String quote) {
    var words = level(quote);
    return A_WORD.matcher(words).find() && lowerCase(level(text)).contains(lowerCase(words));
  }

  public static String level(String text) {
    return text.replace('\u2018', '\'')
        .replace('\u2019', '\'')
        .replace('\u201c', '"')
        .replace('\u201d', '"')
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")
        .replaceAll("[\\s\u00a0]+", " ")
        .strip();
  }

  private static String lowerCase(String text) {
    return text.toLowerCase(Locale.ROOT);
  }
}
