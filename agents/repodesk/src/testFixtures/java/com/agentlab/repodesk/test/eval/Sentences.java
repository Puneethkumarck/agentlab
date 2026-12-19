package com.agentlab.repodesk.test.eval;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@NoArgsConstructor(access = PRIVATE)
final class Sentences {

  private static final Pattern CODE = Pattern.compile("`[^`]*`");
  private static final Pattern LINE =
      Pattern.compile("\\R+\\s*(?:[-*•]|\\d+[.)](?=[ \\t]+\\S))?\\s*");
  private static final Pattern END =
      Pattern.compile("(?<!\\be\\.g|\\bi\\.e|\\betc|\\bvs|\\bU\\.S)[.!?]+\\s+");
  private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]");
  private static final Pattern PASSIVE =
      Pattern.compile(
          "\\b(?:is|are|was|were|be|been|being|gets?|got)\\s+(?:(?:not|never|also|only|then|still"
              + "|now|already|always)\\s+)?(?:[a-z]{2,}ed|built|written|kept|sent|done|made|set|put"
              + "|given|shown|found|held|read|run|lost|told|taken|chosen|left|cut|stopped)\\b",
          Pattern.CASE_INSENSITIVE);

  static List<String> of(String text) {
    var withoutCode = CODE.matcher(text).replaceAll("code");
    return LINE.splitAsStream("\n" + withoutCode)
        .flatMap(line -> Stream.of(END.split(line)))
        .map(String::strip)
        .filter(sentence -> WORD.matcher(sentence).find())
        .toList();
  }

  static int words(String sentence) {
    return (int)
        Stream.of(sentence.split("\\s+")).filter(word -> WORD.matcher(word).find()).count();
  }

  static boolean isPassive(String sentence) {
    return PASSIVE.matcher(sentence).find();
  }
}
