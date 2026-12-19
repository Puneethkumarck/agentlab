package com.agentlab.repodesk.test.github;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.regex.Pattern;

@NoArgsConstructor(access = PRIVATE)
final class DateRange {

  private static final String MOMENT =
      "\\d{4}(?:-\\d\\d(?:-\\d\\d(?:T[\\d:.]+(?:Z|[+-][\\d:]+)?)?)?)?";
  private static final Pattern RANGE =
      Pattern.compile(
          "(?:[<>]=?)?" + MOMENT + "|(?:" + MOMENT + "|\\*)\\.\\.(?:" + MOMENT + "|\\*)");

  static boolean holds(String range, Object time) {
    if (!RANGE.matcher(range).matches()) {
      throw new UnknownQualifierException(range);
    }
    if (!(time instanceof String moment) || moment.isEmpty()) {
      return false;
    }
    if (range.contains("..")) {
      var ends = range.split("\\.\\.", 2);
      return ("*".equals(ends[0]) || holds(">=" + ends[0], time))
          && ("*".equals(ends[1]) || holds("<=" + ends[1], time));
    }
    var bound = range.replaceFirst("^[<>]=?", "");
    var sign = range.substring(0, range.length() - bound.length());
    var order = upTo(moment, bound).compareTo(bound);
    return switch (sign) {
      case ">=" -> order >= 0;
      case ">" -> order > 0;
      case "<=" -> order <= 0;
      case "<" -> order < 0;
      default -> order == 0;
    };
  }

  private static String upTo(String moment, String bound) {
    return moment.substring(0, Math.min(moment.length(), bound.length()));
  }
}
