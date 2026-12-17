package com.agentlab.research.infrastructure.config;

import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.FETCHED_AT;
import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR_SOURCE;
import static com.agentlab.research.test.fixtures.ModelReplyFixtures.RATE_ANSWER;
import static com.agentlab.research.test.fixtures.ModelReplyFixtures.RATE_CALL;
import static com.agentlab.research.test.fixtures.WeatherFixtures.LISBON;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_EXTRACT;
import static com.agentlab.research.test.fixtures.WikipediaFixtures.OCEANARIUM_SOURCE;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.guard.InjectionMarkerGuard;
import com.agentlab.platform.guard.PiiGuard;
import com.agentlab.platform.masking.PiiMasker;
import com.agentlab.platform.run.RunId;

import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class GuardFalsePositiveTest {

  private final PiiGuard pii = new PiiGuard();
  private final InjectionMarkerGuard injection = new InjectionMarkerGuard();

  static Stream<String> ordinaryTexts() {
    return Stream.of(
        "What is 100 NOK in EUR today?",
        "When was the Lisbon Oceanarium opened?",
        "What is the BTC/EUR rate?",
        "What is the population of Lisbon and the BTC/EUR rate?",
        "What is the weather in Lisbon now?",
        "What was the weather in Lisbon on 31 December 1939?",
        "How much warmer is Lisbon than Oslo, and what is 100 NOK in EUR?",
        "What was the weather in Paris, FR on 2026-12-01?",
        "It is 14.2 °C and overcast in Lisbon.",
        "It opened on 22 May 1998.",
        RATE_ANSWER,
        RATE_CALL,
        OCEANARIUM_EXTRACT,
        OCEANARIUM_SOURCE.toString(),
        NOK_EUR_SOURCE.toString(),
        LISBON.toString(),
        FETCHED_AT.toString(),
        RunId.random().toString());
  }

  @ParameterizedTest
  @MethodSource("ordinaryTexts")
  void shouldFindNoPii(String text) {
    // when
    var rule = pii.check(text);

    // then
    assertThat(rule).isEmpty();
  }

  @ParameterizedTest
  @MethodSource("ordinaryTexts")
  void shouldFindNoInjectionMarker(String text) {
    // when
    var rule = injection.check(text);

    // then
    assertThat(rule).isEmpty();
  }

  @ParameterizedTest
  @MethodSource("ordinaryTexts")
  void shouldLeaveTextUnmasked(String text) {
    // when
    var masked = PiiMasker.mask(text);

    // then
    assertThat(masked).isEqualTo(text);
  }
}
