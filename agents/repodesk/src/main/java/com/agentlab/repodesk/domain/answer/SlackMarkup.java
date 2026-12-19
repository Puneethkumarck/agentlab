package com.agentlab.repodesk.domain.answer;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class SlackMarkup {

  private static final Pattern MARKUP =
      Pattern.compile("<([@#!][^<>|]+|[a-z]+:[^<>|]+)(?:\\|([^<>]*))?>");
  private static final String GROUP = "!subteam^";

  public static String plain(String text, UnaryOperator<String> person) {
    return MARKUP
        .matcher(text)
        .replaceAll(
            match -> Matcher.quoteReplacement(plain(match.group(1), match.group(2), person)))
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")
        .strip();
  }

  private static String plain(String target, @Nullable String label, UnaryOperator<String> person) {
    var rest = target.substring(1);
    return switch (target.charAt(0)) {
      case '@' -> person.apply(rest);
      case '#' -> "#" + named(label, "channel");
      case '!' -> named(label, target.startsWith(GROUP) ? "@group" : "@" + rest);
      default -> label == null ? target : label + " (" + target + ")";
    };
  }

  private static String named(@Nullable String label, String other) {
    return label == null || label.isBlank() ? other : label;
  }
}
