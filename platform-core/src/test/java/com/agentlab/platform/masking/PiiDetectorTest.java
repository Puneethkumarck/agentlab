package com.agentlab.platform.masking;

import static java.time.Duration.ofSeconds;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class PiiDetectorTest {

  static Stream<Arguments> detected() {
    return Stream.of(
        Arguments.of("Mail jane.doe+news@example.co.uk today", "email", "Mail [EMAIL] today"),
        Arguments.of("Call +351 21 123 4567 now", "phone", "Call [PHONE] now"),
        Arguments.of("Call +1-202-555-0143 now", "phone", "Call [PHONE] now"),
        Arguments.of("Call (202) 555-0143 now", "phone", "Call [PHONE] now"),
        Arguments.of("Card 4111 1111 1111 1111 ok", "card", "Card [CARD] ok"),
        Arguments.of("Card 4111-1111-1111-1111 ok", "card", "Card [CARD] ok"),
        Arguments.of("Card 5555555555554444 ok", "card", "Card [CARD] ok"),
        Arguments.of("Card 3782 822463 10005 ok", "card", "Card [CARD] ok"),
        Arguments.of("IBAN DE89 3704 0044 0532 0130 00 ok", "iban", "IBAN [IBAN] ok"),
        Arguments.of("IBAN GB82WEST12345698765432 ok", "iban", "IBAN [IBAN] ok"),
        Arguments.of("SSN 123-45-6789 ok", "ssn", "SSN [SSN] ok"),
        Arguments.of("key sk-ant-api03-AbCdEfGh123456 ok", "secret", "key [SECRET] ok"),
        Arguments.of("key sk-proj1234567890abcdefghij ok", "secret", "key [SECRET] ok"),
        Arguments.of("key AKIAIOSFODNN7EXAMPLE ok", "secret", "key [SECRET] ok"),
        Arguments.of("token ghp_abcdefghijklmnopqrstuvwxyz0123 ok", "secret", "token [SECRET] ok"),
        Arguments.of(
            "Authorization: Bearer abcdefghijklmnop.qrstuv ok",
            "secret",
            "Authorization: [SECRET] ok"),
        Arguments.of("use api_key=abc123secret ok", "secret", "use [SECRET] ok"),
        Arguments.of("use password: hunter2 ok", "secret", "use [SECRET] ok"),
        Arguments.of("use token=abc123 ok", "secret", "use [SECRET] ok"),
        Arguments.of(
            "key github_" + "pat_11ABCDEFG0aBcDeFgHiJkL_mNoPqRsTuVwXyZ ok",
            "secret",
            "key [SECRET] ok"),
        Arguments.of("key xapp-1-stand-in-app-token ok", "secret", "key [SECRET] ok"),
        Arguments.of(
            "post to https://hooks.slack.com/services/T0/B0/not-a-real-hook ok",
            "secret",
            "post to https://[SECRET] ok"),
        Arguments.of(
            "a\n-----BEGIN RSA "
                + "PRIVATE KEY-----\nMIIEow\nIBAAKC\n-----END RSA PRIVATE KEY-----\nb",
            "secret",
            "a\n[SECRET]\nb"),
        Arguments.of("-----BEGIN " + "PRIVATE KEY-----\nMIIEow, and no end", "secret", "[SECRET]"));
  }

  @ParameterizedTest
  @MethodSource("detected")
  void shouldDetectEachRule(String text, String rule, String masked) {
    // when
    var found = PiiDetector.firstRule(text);

    // then
    assertThat(found).contains(rule);
  }

  @ParameterizedTest
  @MethodSource("detected")
  void shouldMaskEachRuleWithItsPlaceholder(String text, String rule, String masked) {
    // when
    var result = PiiMasker.mask(text);

    // then
    assertThat(result).isEqualTo(masked);
  }

  static Stream<Arguments> touching() {
    return Stream.of(
        Arguments.of("a@b.com_c@d.org", "[EMAIL][EMAIL]"),
        Arguments.of("a@b.com-c@d.org", "[EMAIL][EMAIL]"),
        Arguments.of("a@b.com,c@d.org", "[EMAIL],[EMAIL]"),
        Arguments.of("a@b@c.org", "a@[EMAIL]"),
        Arguments.of("é.a@b.com", "é[EMAIL]"),
        Arguments.of("a@b.com.1", "[EMAIL].1"),
        Arguments.of("a@" + "1.".repeat(126) + "com", "[EMAIL]"),
        Arguments.of("a@" + "b.".repeat(125) + "co.uk", "[EMAIL]"),
        Arguments.of("a@" + "bc.".repeat(127) + "uk", "[EMAIL].uk"));
  }

  @ParameterizedTest
  @MethodSource("touching")
  void shouldMaskAddressesThatTouchOtherText(String text, String masked) {
    // when
    var result = PiiMasker.mask(text);

    // then
    assertThat(result).isEqualTo(masked);
  }

  static Stream<String> longWithoutSpaces() {
    return Stream.of(
        "a".repeat(60_000),
        "a.".repeat(30_000),
        "token=" + "=".repeat(60_000),
        "token=".repeat(10_000),
        "a@" + "a".repeat(60_000),
        "a@" + "1.".repeat(30_000));
  }

  @ParameterizedTest
  @MethodSource("longWithoutSpaces")
  void shouldCheckLongTextWithoutSpacesInTime(String text) {
    // when
    var found = CompletableFuture.supplyAsync(() -> PiiDetector.firstRule(text));

    // then
    assertThat(found).succeedsWithin(ofSeconds(1)).isEqualTo(Optional.empty());
  }

  @ParameterizedTest
  @MethodSource("longWithoutSpaces")
  void shouldMaskLongTextWithoutSpacesInTime(String text) {
    // when
    var masked = CompletableFuture.supplyAsync(() -> PiiMasker.mask(text));

    // then
    assertThat(masked).succeedsWithin(ofSeconds(1)).isEqualTo(text);
  }

  static Stream<String> ordinary() {
    return Stream.of(
        "What is 100 NOK in EUR on 2026-12-16?",
        "Rates for 2026-12-16 2026-12-17 2026-12-18",
        "Lisbon is at 38.7223, -9.1393 and +38.7223",
        "It rose 1,234,567.89 EUR, about 8.51 EUR per 100 NOK",
        "Revision 1265432109 of the article",
        "Revision 1265432109876 of the article",
        "Card 4111 1111 1111 1112 fails Luhn",
        "IBAN DE89 3704 0044 0532 0130 01 fails mod-97",
        "The temperature was +12 °C at 14:00 on 1998-05-22",
        "Population 567,131 in 2021; area 100.05 km2",
        "Ask me anything about the C++ language",
        "Skeleton key and the password reset policy of Wikipedia",
        "Compare the weather in Lisbon in 2023 2024 2025 2026",
        "What was 100 000 2024 JPY in EUR?",
        "Who directed The Secret: Dare to Dream?",
        "Its token: a coin used on the Lisbon trams");
  }

  @ParameterizedTest
  @MethodSource("ordinary")
  void shouldFindNoRuleInOrdinaryData(String text) {
    // when
    var found = PiiDetector.firstRule(text);

    // then
    assertThat(found).isEmpty();
  }

  @ParameterizedTest
  @MethodSource("ordinary")
  void shouldLeaveOrdinaryDataUnmasked(String text) {
    // when
    var result = PiiMasker.mask(text);

    // then
    assertThat(result).isEqualTo(text);
  }

  @ParameterizedTest
  @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
  void shouldLeaveRunIdsAlone(int seed) {
    // given
    var runId = new UUID(seed * 1_000_000_007L, seed * 2_000_000_011L).toString();
    var text = "run " + runId + " stopped";

    // when
    var result = PiiMasker.mask(text);

    // then
    assertThat(result).isEqualTo(text);
  }
}
