package com.agentlab.regulation.domain.answer;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

record TermForm(List<String> words) {

  private static final Pattern QUOTES = Pattern.compile("[‘’“”\"']");
  private static final Pattern SPACES = Pattern.compile("\\s+");
  private static final Pattern PLURAL = Pattern.compile("(?<=[^s])s$");
  private static final Set<String> TELL_NOTHING =
      Set.of("a", "an", "and", "by", "for", "in", "of", "on", "or", "the", "to", "with");

  TermForm {
    words = List.copyOf(words);
  }

  static TermForm of(String term) {
    var plain = QUOTES.matcher(term).replaceAll("").strip().toLowerCase(Locale.ROOT);
    return new TermForm(
        Arrays.stream(SPACES.split(plain))
            .filter(word -> !word.isBlank())
            .map(word -> PLURAL.matcher(word).replaceFirst(""))
            .toList());
  }

  boolean isEmpty() {
    return words.isEmpty();
  }

  boolean sharesAWordWith(TermForm other) {
    return words.stream()
        .filter(word -> !TELL_NOTHING.contains(word))
        .anyMatch(other.words()::contains);
  }
}
