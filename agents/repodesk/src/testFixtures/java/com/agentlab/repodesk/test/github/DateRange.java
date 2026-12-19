package com.agentlab.repodesk.test.github;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
final class DateRange {

  static boolean holds(String range, Object time) {
    if (!(time instanceof String moment) || moment.isEmpty()) {
      return false;
    }
    if (range.contains("..")) {
      var ends = range.split("\\.\\.", 2);
      return holds(">=" + ends[0], time) && holds("<=" + ends[1], time);
    }
    var bound = range.replaceFirst("^[<>]=?", "");
    var sign = range.substring(0, range.length() - bound.length());
    var order = "*".equals(bound) ? 0 : upTo(moment, bound).compareTo(bound);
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
