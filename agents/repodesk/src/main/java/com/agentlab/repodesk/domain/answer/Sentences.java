package com.agentlab.repodesk.domain.answer;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@NoArgsConstructor(access = PRIVATE)
public final class Sentences {

  public static final int MAX_WORDS = 25;

  private static final Pattern CODE = Pattern.compile("`[^`\\r\\n]*`");
  private static final Pattern SPACES = Pattern.compile("\\s+", Pattern.UNICODE_CHARACTER_CLASS);
  private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]");
  private static final String LINE = "\\R+\\s*(?:[-*•](?=\\s)|\\d+[.)](?=[ \\t]+\\S))?\\s*";
  private static final String NEVER_LAST = "(?<!\\be\\.g|\\bi\\.e|\\bvs)";
  private static final String SOMETIMES_LAST = "(?!(?<=\\betc|\\bU\\.S)\\.\\s+\\p{Ll})";
  private static final String END =
      NEVER_LAST + SOMETIMES_LAST + "(?<marks>[.!?]+[\"'”’)\\]]*)\\s+";
  private static final Pattern BREAK =
      Pattern.compile(LINE + "|" + END, Pattern.UNICODE_CHARACTER_CLASS);

  public static List<String> of(String text) {
    var lines = "\n" + text;
    var breaks = breaksOf(lines);
    var sentences = new ArrayList<String>();
    var start = 0;
    while (breaks.find()) {
      sentences.add(lines.substring(start, endBefore(breaks)));
      start = breaks.end();
    }
    sentences.add(lines.substring(start));
    return sentences.stream()
        .map(String::strip)
        .filter(sentence -> WORD.matcher(sentence).find())
        .toList();
  }

  public static int endOf(int count, String text) {
    var lines = "\n" + text;
    var breaks = breaksOf(lines);
    var start = 0;
    var found = 0;
    while (breaks.find()) {
      var end = endBefore(breaks);
      if (WORD.matcher(lines.substring(start, end)).find() && ++found == count) {
        return end - 1;
      }
      start = breaks.end();
    }
    return text.length();
  }

  private static Matcher breaksOf(String lines) {
    return BREAK.matcher(CODE.matcher(lines).replaceAll(code -> "x".repeat(code.group().length())));
  }

  private static int endBefore(Matcher breaks) {
    var marks = breaks.group("marks");
    return breaks.start() + (marks == null ? 0 : marks.length());
  }

  public static int words(String sentence) {
    return (int)
        Stream.of(SPACES.split(CODE.matcher(sentence).replaceAll("code")))
            .filter(word -> WORD.matcher(word).find())
            .count();
  }
}
