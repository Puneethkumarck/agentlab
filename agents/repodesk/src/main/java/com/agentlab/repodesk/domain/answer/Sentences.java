package com.agentlab.repodesk.domain.answer;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@NoArgsConstructor(access = PRIVATE)
public final class Sentences {

  public static final int MAX_WORDS = 25;

  private static final Pattern CODE = Pattern.compile("`[^`]*`");
  private static final Pattern LINE =
      Pattern.compile("\\R+\\s*(?:[-*•]|\\d+[.)](?=[ \\t]+\\S))?\\s*");
  private static final Pattern END =
      Pattern.compile("(?<!\\be\\.g|\\bi\\.e|\\betc|\\bvs|\\bU\\.S)[.!?]+[\"'”’)\\]]*\\s+");
  private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]");

  public static List<String> of(String text) {
    var withoutCode = CODE.matcher(text).replaceAll("code");
    return LINE.splitAsStream("\n" + withoutCode)
        .flatMap(line -> Stream.of(END.split(line)))
        .map(String::strip)
        .filter(sentence -> WORD.matcher(sentence).find())
        .toList();
  }

  public static int words(String sentence) {
    return (int)
        Stream.of(sentence.split("\\s+")).filter(word -> WORD.matcher(word).find()).count();
  }
}
