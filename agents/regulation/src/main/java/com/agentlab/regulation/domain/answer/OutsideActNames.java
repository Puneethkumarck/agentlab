package com.agentlab.regulation.domain.answer;

import static java.util.regex.Pattern.CASE_INSENSITIVE;
import static java.util.regex.Pattern.UNICODE_CASE;
import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.Comparator;
import java.util.Optional;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@NoArgsConstructor(access = PRIVATE)
final class OutsideActNames {

  private static final int MAX_NAME_CHARS = 200;
  private static final Pattern NUMBER = Pattern.compile("\\d+/\\d+");
  private static final String WRITTEN_WITH_NUMBER =
      "(?:(?:Regulation|Directive|Decision) (?:\\([A-Z, ]+\\) )?(?:No )?)?(?<!\\d)%s(?!\\d)(?:/[A-Z]+)?";
  private static final String KIND = "\\b(?:Act|Regulation|Directive|Decision|Law|Code)\\b";
  private static final Pattern NAMED_ACT =
      Pattern.compile("(?=.*" + KIND + ").*(?!" + KIND + ")\\b\\p{Lu}.*");

  static Optional<String> asWritten(String act, String shown) {
    var numbers = NUMBER.matcher(act).results().map(MatchResult::group).distinct().toList();
    if (numbers.isEmpty()) {
      return named(act, shown);
    }
    var written =
        numbers.stream().map(number -> numbered(number, shown)).flatMap(Optional::stream).toList();
    return written.size() == numbers.size()
        ? Optional.of(written.stream().collect(Collectors.joining(" and ")))
        : Optional.empty();
  }

  private static Optional<String> numbered(String number, String shown) {
    return Pattern.compile(WRITTEN_WITH_NUMBER.formatted(number))
        .matcher(shown)
        .results()
        .map(MatchResult::group)
        .max(Comparator.comparingInt(String::length));
  }

  private static Optional<String> named(String act, String shown) {
    if (act.isBlank() || act.length() > MAX_NAME_CHARS) {
      return Optional.empty();
    }
    return Pattern.compile(
            "(?<!\\w)" + Pattern.quote(act) + "(?!\\w)", CASE_INSENSITIVE | UNICODE_CASE)
        .matcher(shown)
        .results()
        .map(MatchResult::group)
        .filter(name -> NAMED_ACT.matcher(name).matches())
        .findFirst();
  }
}
