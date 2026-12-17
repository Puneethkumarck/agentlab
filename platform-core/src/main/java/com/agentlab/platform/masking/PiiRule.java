package com.agentlab.platform.masking;

import java.util.function.Predicate;
import java.util.regex.Pattern;

/** One kind of PII or secret: its name, its placeholder, its pattern and a check on each match. */
record PiiRule(String name, String placeholder, Pattern pattern, Predicate<String> valid) {

  static PiiRule of(String name, String placeholder, String regex) {
    return new PiiRule(name, placeholder, Pattern.compile(regex), match -> true);
  }

  static PiiRule of(String name, String placeholder, String regex, Predicate<String> valid) {
    return new PiiRule(name, placeholder, Pattern.compile(regex), valid);
  }
}
