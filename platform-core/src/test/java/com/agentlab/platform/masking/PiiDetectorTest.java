package com.agentlab.platform.masking;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class PiiDetectorTest {

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "Mail jane.doe+news@example.co.uk today | email | Mail [EMAIL] today",
        "Call +351 21 123 4567 now | phone | Call [PHONE] now",
        "Call +1-202-555-0143 now | phone | Call [PHONE] now",
        "Call (202) 555-0143 now | phone | Call [PHONE] now",
        "Card 4111 1111 1111 1111 ok | card | Card [CARD] ok",
        "Card 4111-1111-1111-1111 ok | card | Card [CARD] ok",
        "Card 5555555555554444 ok | card | Card [CARD] ok",
        "Card 3782 822463 10005 ok | card | Card [CARD] ok",
        "IBAN DE89 3704 0044 0532 0130 00 ok | iban | IBAN [IBAN] ok",
        "IBAN GB82WEST12345698765432 ok | iban | IBAN [IBAN] ok",
        "SSN 123-45-6789 ok | ssn | SSN [SSN] ok",
        "key sk-ant-api03-AbCdEfGh123456 ok | secret | key [SECRET] ok",
        "key sk-proj1234567890abcdefghij ok | secret | key [SECRET] ok",
        "key AKIAIOSFODNN7EXAMPLE ok | secret | key [SECRET] ok",
        "token ghp_abcdefghijklmnopqrstuvwxyz0123 ok | secret | token [SECRET] ok",
        "Authorization: Bearer abcdefghijklmnop.qrstuv ok | secret | Authorization: [SECRET] ok",
        "use api_key=abc123secret ok | secret | use [SECRET] ok",
        "use password: hunter2 ok | secret | use [SECRET] ok"
      })
  void shouldDetectAndMaskEachRule(String text, String rule, String masked) {
    // when
    var found = PiiDetector.firstRule(text);
    var result = PiiMasker.mask(text);

    // then
    assertThat(found).contains(rule);
    assertThat(result).isEqualTo(masked);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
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
        "Skeleton key and the password reset policy of Wikipedia"
      })
  void shouldLeaveOrdinaryDataAlone(String text) {
    // when
    var found = PiiDetector.firstRule(text);
    var result = PiiMasker.mask(text);

    // then
    assertThat(found).isEmpty();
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
