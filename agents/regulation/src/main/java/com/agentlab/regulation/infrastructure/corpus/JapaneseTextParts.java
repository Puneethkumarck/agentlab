package com.agentlab.regulation.infrastructure.corpus;

import java.util.Optional;
import java.util.regex.Pattern;

record JapaneseTextParts(
    String prose, String firstColumn, String replacementWording, Optional<String> lawOfTheTable) {

  private static final char LEFT_OUT = '\0';
  private static final String ROW = "|";
  private static final String NEXT_CELL = " | ";
  private static final Pattern TABLE_OF_A_LAW =
      Pattern.compile("the table below in (?:the provisions of )?the " + JapaneseLawName.FORM);

  static JapaneseTextParts of(String text) {
    var prose = new StringBuilder(text);
    var firstColumn = new StringBuilder(text);
    var replacement = new StringBuilder(text);
    var start = 0;
    for (var line : text.split("\n", -1)) {
      var end = start + line.length();
      if (line.startsWith(ROW)) {
        var next = line.indexOf(NEXT_CELL, 1);
        var behindTheFirst = next < 0 ? end : start + next;
        leaveOut(prose, start, end);
        leaveOut(firstColumn, behindTheFirst, end);
        leaveOut(replacement, start, behindTheFirst);
      } else {
        leaveOut(firstColumn, start, end);
        separateQuotes(line, start, prose, replacement);
      }
      start = end + 1;
    }
    var law = TABLE_OF_A_LAW.matcher(text);
    return new JapaneseTextParts(
        prose.toString(),
        firstColumn.toString(),
        replacement.toString(),
        law.find() ? Optional.ofNullable(law.group("law")) : Optional.empty());
  }

  private static void separateQuotes(
      String line, int start, StringBuilder prose, StringBuilder replacement) {
    var isQuoted = false;
    for (var at = 0; at < line.length(); at++) {
      if (line.charAt(at) == '"') {
        isQuoted = !isQuoted;
      } else {
        (isQuoted ? prose : replacement).setCharAt(start + at, LEFT_OUT);
      }
    }
  }

  private static void leaveOut(StringBuilder part, int from, int to) {
    for (var at = from; at < to; at++) {
      part.setCharAt(at, LEFT_OUT);
    }
  }
}
