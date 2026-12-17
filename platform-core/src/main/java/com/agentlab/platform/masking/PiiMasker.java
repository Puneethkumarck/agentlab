package com.agentlab.platform.masking;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.regex.Matcher;

@NoArgsConstructor(access = PRIVATE)
public final class PiiMasker {

  public static String mask(String text) {
    var masked = text;
    for (var rule : PiiDetector.RULES) {
      masked =
          rule.pattern()
              .matcher(masked)
              .replaceAll(match ->
                  Matcher.quoteReplacement(
                      rule.valid().test(match.group()) ? rule.placeholder() : match.group()));
    }
    return masked;
  }
}
