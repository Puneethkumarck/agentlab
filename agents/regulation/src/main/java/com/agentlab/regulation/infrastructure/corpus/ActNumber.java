package com.agentlab.regulation.infrastructure.corpus;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

record ActNumber(char kind, int year, int number) {

  static final String WRITTEN =
      "(?:(?:Council|Commission|Delegated|Implementing) )*(?:Regulation|Directive|Decision)s?"
          + "(?: \\((?:EU|EC|EEC|EU, Euratom)\\))?(?: No)? \\d+/\\d+(?:/(?:EC|EU|EEC))?";

  private static final Pattern PARTS =
      Pattern.compile("\\D*?(?<no> No)? (?<first>\\d+)/(?<second>\\d+).*");
  private static final Pattern CELEX =
      Pattern.compile("[03](?<year>\\d{4})(?<kind>[RLD])(?<number>\\d{4}).*");

  static ActNumber ofWritten(String name) {
    var parts = PARTS.matcher(name);
    if (!parts.matches()) {
      throw new IllegalArgumentException("Not an act's number: " + name);
    }
    var first = Integer.parseInt(parts.group("first"));
    var second = Integer.parseInt(parts.group("second"));
    var numberFirst = parts.group("no") != null;
    return new ActNumber(
        kindIn(name), inFull(numberFirst ? second : first), numberFirst ? first : second);
  }

  static Optional<ActNumber> ofIdentifier(String identifier) {
    var celex = CELEX.matcher(identifier);
    return celex.matches()
        ? Optional.of(
            new ActNumber(
                celex.group("kind").charAt(0),
                Integer.parseInt(celex.group("year")),
                Integer.parseInt(celex.group("number"))))
        : Optional.empty();
  }

  static char kindIn(String text) {
    var lower = text.toLowerCase(Locale.ROOT);
    if (lower.contains("regulation")) {
      return 'R';
    }
    return lower.contains("directive") ? 'L' : 'D';
  }

  private static int inFull(int year) {
    return year < 100 ? 1900 + year : year;
  }
}
