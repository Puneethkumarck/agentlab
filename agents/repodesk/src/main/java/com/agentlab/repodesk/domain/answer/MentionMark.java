package com.agentlab.repodesk.domain.answer;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@NoArgsConstructor(access = PRIVATE)
public final class MentionMark {

  private static final char START = '\uE000';
  private static final char END = '\uE001';
  private static final Pattern MARK = Pattern.compile(START + "([^" + END + "]*)" + END);

  public static String of(String userId) {
    return START + userId + END;
  }

  static boolean isIn(String text, String userId) {
    return text.contains(of(userId));
  }

  static String replaced(String text, UnaryOperator<String> name) {
    return MARK.matcher(text)
        .replaceAll(match -> Matcher.quoteReplacement(name.apply(match.group(1))));
  }
}
