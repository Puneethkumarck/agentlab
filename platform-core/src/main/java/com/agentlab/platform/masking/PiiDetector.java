package com.agentlab.platform.masking;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

@NoArgsConstructor(access = PRIVATE)
public final class PiiDetector {

  private static final Pattern DIGIT = Pattern.compile("\\d");
  private static final Pattern YEARS =
      Pattern.compile("(?:(?:19|20)\\d{2}[ -]){3,}(?:19|20)\\d{2}");

  /**
   * The rules run on text of any length, so each must take time in proportion to it. An address
   * starts at the edge of a run of its characters, or where the last match ended, and has at most
   * the 127 labels that DNS allows.
   */
  static final List<PiiRule> RULES =
      List.of(
          PiiRule.of(
              "secret",
              "[SECRET]",
              "sk-ant-[A-Za-z0-9_-]{8,}"
                  + "|\\bsk-[A-Za-z0-9_-]{20,}"
                  + "|\\bAKIA[0-9A-Z]{16}\\b"
                  + "|\\bgh[pousr]_[A-Za-z0-9]{20,}"
                  + "|\\bgithub_pat_[A-Za-z0-9_]{20,}"
                  + "|\\bxox[abprs]-[A-Za-z0-9-]{10,}"
                  + "|\\bxapp-[A-Za-z0-9-]{10,}"
                  + "|\\bhooks\\.slack\\.com/(?:services|workflows|triggers)/[\\w/-]+"
                  + "|-----BEGIN [A-Z ]*PRIVATE KEY-----(?s:.*?)(?:-----END [A-Z ]*PRIVATE KEY-----|\\z)"
                  + "|(?i)\\bbearer\\s+[A-Za-z0-9._~+/-]{16,}=*"),
          PiiRule.of(
              "secret",
              "[SECRET]",
              "(?i)\\b(?:api[_-]?key|access[_-]?token|token|secret|passwo?r?d)\\s*[:=]\\s*"
                  + "[\"']?[^\\s\"',;]+",
              PiiDetector::credentialValue),
          PiiRule.of(
              "email",
              "[EMAIL]",
              "(?:\\G|(?<![A-Za-z0-9._%+-]))[A-Za-z0-9._%+-]++"
                  + "@[A-Za-z0-9-]++(?:\\.[A-Za-z0-9-]++){0,125}\\.[A-Za-z]{2,}"),
          PiiRule.of(
              "iban",
              "[IBAN]",
              "\\b[A-Z]{2}\\d{2}(?: ?[A-Z0-9]{4}){2,7}(?: ?[A-Z0-9]{1,3})?\\b",
              PiiDetector::ibanChecksum),
          PiiRule.of(
              "card",
              "[CARD]",
              "\\b\\d{13,19}\\b"
                  + "|\\b\\d{4}([ -])\\d{4}\\1\\d{4}\\1\\d{1,7}\\b"
                  + "|\\b3[47]\\d{2}([ -])\\d{6}\\2\\d{5}\\b",
              PiiDetector::cardNumber),
          PiiRule.of("ssn", "[SSN]", "(?<![\\d-])\\d{3}-\\d{2}-\\d{4}(?![\\d-])"),
          PiiRule.of(
              "phone",
              "[PHONE]",
              "(?<![\\w+])\\+\\d{1,3}(?:[ -]?\\(?\\d{1,4}\\)?){2,5}(?!\\w)"
                  + "|(?<![\\w(])\\([2-9]\\d{2}\\) ?\\d{3}[ .-]\\d{4}(?!\\w)"
                  + "|(?<![\\w(.-])[2-9]\\d{2}([.-])\\d{3}\\1\\d{4}(?![\\w.-])",
              PiiDetector::phoneDigits));

  public static Optional<String> firstRule(String text) {
    return RULES.stream().filter(rule -> matches(rule, text)).map(PiiRule::name).findFirst();
  }

  private static boolean matches(PiiRule rule, String text) {
    var matcher = rule.pattern().matcher(text);
    while (matcher.find()) {
      if (rule.valid().test(matcher.group())) {
        return true;
      }
    }
    return false;
  }

  private static boolean credentialValue(String match) {
    return DIGIT.matcher(match).find();
  }

  private static boolean cardNumber(String match) {
    if (YEARS.matcher(match).matches()) {
      return false;
    }
    var digits = match.replaceAll("[ -]", "");
    if (digits.length() < 13
        || digits.length() > 19
        || digits.charAt(0) < '2'
        || digits.charAt(0) > '6') {
      return false;
    }
    var sum = 0;
    for (var i = 0; i < digits.length(); i++) {
      var digit = digits.charAt(digits.length() - 1 - i) - '0';
      if (i % 2 == 1) {
        digit = digit * 2 > 9 ? digit * 2 - 9 : digit * 2;
      }
      sum += digit;
    }
    return sum % 10 == 0;
  }

  private static boolean ibanChecksum(String match) {
    var iban = match.replace(" ", "");
    if (iban.length() < 15 || iban.length() > 34) {
      return false;
    }
    var rearranged = iban.substring(4) + iban.substring(0, 4);
    var remainder = 0;
    for (var i = 0; i < rearranged.length(); i++) {
      var value = Character.digit(rearranged.charAt(i), 36);
      remainder = (value > 9 ? remainder * 100 : remainder * 10) + value;
      remainder %= 97;
    }
    return remainder == 1;
  }

  private static boolean phoneDigits(String match) {
    var digits = match.replaceAll("\\D", "").length();
    return digits >= 8 && digits <= 15;
  }
}
