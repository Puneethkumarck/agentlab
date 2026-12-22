package com.agentlab.regulation.infrastructure.corpus;

import static java.util.function.Predicate.not;
import static java.util.stream.Collectors.joining;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.springframework.util.StringUtils;

record UsLawName(String law, String within, String cite, int start, int end) {

  private static final String UNNAMED = "Act";
  private static final Pattern MAY_BE_NAMED = Pattern.compile("\\b[Tt]he [A-Z]");
  private static final Pattern WRITTEN =
      Pattern.compile(
          """
          (?:[Tt]he\\ (?<name>(?:(?:[A-Z][\\w’.–-]*|of|and(?!\\ the\\ )|for|the|through|to|in)(?:,\\ (?!the\\ )|\\ ))*?\
          (?:Act(?:\\ Amendments)?|Statutes)\\b(?:\\ of\\ \\d{4})?)\
          |(?<title>[Tt]itle\\ \\d+),\\ (?<code>United\\ States\\ Code|Code\\ of\\ Federal\\ Regulations)\
          |(?<public>Public\\ Law\\ \\d+[–-]\\d+))\
          (?:\\ \\((?<cite>(?:\\d+\\ U\\.S\\.C\\.|Public\\ Law)\\ [^()\\n]*(?:\\([0-9A-Za-z]+\\)[^()\\n]*)*)\\))?\
          """,
          Pattern.COMMENTS);

  static Optional<UsLawName> at(int position, String text) {
    var written = WRITTEN.matcher(text).region(position, text.length());
    return written.lookingAt() ? Optional.of(of(written)) : Optional.empty();
  }

  static Optional<String> lastNamedIn(String text) {
    return MAY_BE_NAMED
        .matcher(text)
        .results()
        .flatMap(start -> at(start.start(), text).stream())
        .filter(UsLawName::isNamed)
        .map(UsLawName::law)
        .reduce((earlier, later) -> later);
  }

  UsLawName called(String name) {
    return new UsLawName(name, within, cite, start, end);
  }

  boolean isCited() {
    return !cite.isEmpty();
  }

  boolean isATitle() {
    return !within.isEmpty();
  }

  boolean isNamed() {
    return !UNNAMED.equals(law);
  }

  String placed(String place) {
    var inFull =
        Stream.of(place, within)
            .filter(not(String::isEmpty))
            .map(StringUtils::uncapitalize)
            .collect(joining(" of "));
    if (!isCited()) {
      return inFull;
    }
    return inFull.isEmpty() ? cite : "%s (%s)".formatted(inFull, cite);
  }

  private static UsLawName of(Matcher written) {
    var cite = Optional.ofNullable(written.group("cite")).orElse("");
    if (written.group("title") != null) {
      return new UsLawName(
          written.group("code"), written.group("title"), cite, written.start(), written.end());
    }
    var name = written.group("name") == null ? written.group("public") : written.group("name");
    var start = written.group("name") == null ? written.start() : written.start("name");
    return new UsLawName(name, "", cite, start, written.end());
  }
}
