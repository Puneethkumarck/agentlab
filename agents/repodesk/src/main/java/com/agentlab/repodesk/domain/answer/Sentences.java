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
  private static final Pattern TWO_SIGNS_A_WORD =
      Pattern.compile("[\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}\u30fc]");
  private static final Pattern FIVE_SIGNS_A_WORD =
      Pattern.compile("[\\p{IsThai}\\p{IsLao}\\p{IsKhmer}\\p{IsMyanmar}]");
  private static final String LINE = "\\R+\\s*(?:[-*•](?=\\s)|\\d+[.)](?=[ \\t]+\\S))?\\s*";
  private static final String NEVER_LAST = "(?<!\\be\\.g|\\bi\\.e|\\bvs)";
  private static final String SOMETIMES_LAST = "(?!(?<=\\betc|\\bU\\.S)\\.\\s+\\p{Ll})";
  private static final String NOT_IN_LETTERS =
      "(?!(?<=[\\s(]\\p{L})\\.\\s+\\p{L}\\.)(?!(?<=[\\s(]\\p{L}\\.\\s\\p{L})\\.)";
  private static final String CLOSING = "[\"'”’»」』）)\\]]";
  private static final String END =
      NEVER_LAST
          + SOMETIMES_LAST
          + NOT_IN_LETTERS
          + "(?<marks>[.!?\u0589\u061f\u06d4]+"
          + CLOSING
          + "*)\\s+";
  private static final String EAST = "[\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}]";
  private static final String WIDE_END =
      "(?<wide>[。！？｡\u0964\u1362\u17d4\u104b]+(?:"
          + CLOSING
          + "++(?!\\p{L})|(?!"
          + CLOSING
          + "))|(?<="
          + EAST
          + ")[.!?]+(?="
          + EAST
          + "))\\s*";
  private static final Pattern BREAK =
      Pattern.compile(LINE + "|" + END + "|" + WIDE_END, Pattern.UNICODE_CHARACTER_CLASS);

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
    return Stream.of("marks", "wide")
        .filter(name -> breaks.group(name) != null)
        .map(breaks::end)
        .findFirst()
        .orElseGet(breaks::start);
  }

  public static int words(String sentence) {
    var text = CODE.matcher(sentence).replaceAll("code");
    return (int) tokens(text).filter(word -> WORD.matcher(word).find()).count()
        + wordsWithoutSpaces(text);
  }

  public static int tokensAndWords(String text) {
    return (int) tokens(text).count() + wordsWithoutSpaces(text);
  }

  private static Stream<String> tokens(String text) {
    var spaced =
        FIVE_SIGNS_A_WORD.matcher(TWO_SIGNS_A_WORD.matcher(text).replaceAll(" ")).replaceAll(" ");
    return Stream.of(SPACES.split(spaced)).filter(token -> !token.isEmpty());
  }

  private static int wordsWithoutSpaces(String text) {
    return Math.ceilDiv((int) TWO_SIGNS_A_WORD.matcher(text).results().count(), 2)
        + Math.ceilDiv((int) FIVE_SIGNS_A_WORD.matcher(text).results().count(), 5);
  }
}
