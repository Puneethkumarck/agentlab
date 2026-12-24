package com.agentlab.regulation.test.eval;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

@NoArgsConstructor(access = PRIVATE)
final class NamedJurisdiction {

  private static final Pattern NAME =
      Pattern.compile(
          "\\bU\\.S\\.|\\bUS\\b(?! (dollars?|Treasury)\\b)|\\b(EU|European Union|[Mm]ember [Ss]tates?|euro area"
              + "|EBA|ESMA|MiCA|E-Money Directive|GENIUS|United States|Americans?"
              + "|Japan|Japanese|Payment Services Act|Singapore|Germany"
              + "|UAE|United Arab Emirates|Dubai|VARA|Abu Dhabi|ADGM)\\b");
  private static final Pattern TERM_OF_ONE =
      Pattern.compile(
          "\\b(e-money|electronic money|asset-referenced token|retail holder)",
          Pattern.CASE_INSENSITIVE);

  static boolean in(String question) {
    return NAME.matcher(question).find();
  }

  static Optional<String> term(String question) {
    return TERM_OF_ONE
        .matcher(question)
        .results()
        .map(MatchResult::group)
        .map(term -> term.toLowerCase(Locale.ROOT))
        .findFirst();
  }
}
