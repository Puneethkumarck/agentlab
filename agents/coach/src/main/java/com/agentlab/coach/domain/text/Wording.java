package com.agentlab.coach.domain.text;

import static java.util.regex.Pattern.CASE_INSENSITIVE;
import static java.util.regex.Pattern.LITERAL;
import static java.util.regex.Pattern.UNICODE_CASE;
import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.Optional;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@NoArgsConstructor(access = PRIVATE)
public final class Wording {

  private static final Pattern A_WORD = Pattern.compile("[\\p{L}\\p{N}]");

  public static Optional<String> passage(String text, String quote) {
    var level = level(text);
    return Stream.of(level(quote), level(unescaped(quote)))
        .filter(words -> A_WORD.matcher(words).find())
        .flatMap(words ->
            Pattern.compile(words, LITERAL | CASE_INSENSITIVE | UNICODE_CASE)
                .matcher(level)
                .results())
        .map(MatchResult::group)
        .findFirst();
  }

  public static String level(String text) {
    return text.replace('\u2018', '\'')
        .replace('\u2019', '\'')
        .replace('\u201c', '"')
        .replace('\u201d', '"')
        .replaceAll("[\\s\u00a0]+", " ")
        .strip();
  }

  public static String unescaped(String text) {
    return text.replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&");
  }
}
