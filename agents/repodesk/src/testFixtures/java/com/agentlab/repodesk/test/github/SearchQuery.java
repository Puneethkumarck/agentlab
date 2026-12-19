package com.agentlab.repodesk.test.github;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

record SearchQuery(List<Phrase> phrases, List<Qualifier> qualifiers) {

  private static final Pattern PART =
      Pattern.compile(
          "(-?)([A-Za-z-]+):(?:\"([^\"]*)\"|(\\S+))|(-?)\"([^\"]+)\"|(-(?=\\w))?(\\S+)");

  private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}_]+");

  record Qualifier(String name, String value, boolean excluded) {}

  record Phrase(Pattern pattern, boolean excluded) {

    static Phrase of(String text, boolean excluded, UnaryOperator<String> forms) {
      var words = new ArrayList<String>();
      WORD.matcher(text).results().forEach(word -> words.add(forms.apply(word.group())));
      var pattern =
          "(?<![\\p{L}\\p{N}_])" + String.join("[^\\p{L}\\p{N}_]+", words) + "(?![\\p{L}\\p{N}_])";
      return new Phrase(
          Pattern.compile(pattern, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE), excluded);
    }

    boolean isIn(String text) {
      return pattern.matcher(text).find();
    }
  }

  static SearchQuery ofCode(String query) {
    return of(query, UnaryOperator.identity());
  }

  static SearchQuery ofProse(String query) {
    return of(query, word -> word.replaceFirst("(?i)(?<=[a-z]{2}[^s\\W_])s$", "") + "s?");
  }

  private static SearchQuery of(String query, UnaryOperator<String> forms) {
    var phrases = new ArrayList<Phrase>();
    var qualifiers = new ArrayList<Qualifier>();
    var part = PART.matcher(query);
    var excludeNext = false;
    while (part.find()) {
      if ("OR".equals(part.group(8))) {
        throw new UnknownQualifierException("OR");
      }
      if ("AND".equals(part.group(8)) || "NOT".equals(part.group(8))) {
        excludeNext = "NOT".equals(part.group(8));
        continue;
      }
      if (part.group(2) != null) {
        var value = part.group(3) == null ? part.group(4) : part.group(3);
        qualifiers.add(
            new Qualifier(part.group(2), value, excludeNext || !part.group(1).isEmpty()));
      } else if (part.group(6) != null) {
        phrases.add(Phrase.of(part.group(6), excludeNext || !part.group(5).isEmpty(), forms));
      } else if (part.group(8).matches(".*[\\p{L}\\p{N}_].*")) {
        phrases.add(Phrase.of(part.group(8), excludeNext || part.group(7) != null, forms));
      }
      excludeNext = false;
    }
    return new SearchQuery(phrases, qualifiers);
  }

  boolean hasWordsOf(Predicate<Phrase> isFound) {
    return phrases.stream().allMatch(phrase -> phrase.excluded() != isFound.test(phrase));
  }

  <T> boolean fits(T item, BiPredicate<T, Qualifier> fits) {
    return qualifiers.stream()
        .allMatch(qualifier -> qualifier.excluded() != fits.test(item, qualifier));
  }
}
