package com.agentlab.coach.domain.memory;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class OwnWordsTest {

  private static final String MESSAGE =
      """
      Hello. I am not an expert. I work
      as a nurse, and I\u2019m on nights!
      > I am a pilot.
      ```
      I am a robot.
      ```
      Can we start?\
      """;

  static Stream<Arguments> quotes() {
    return Stream.of(
        Arguments.of("Hello.", "Hello."),
        Arguments.of("an expert", "I am not an expert."),
        Arguments.of("work as a nurse", "I work as a nurse, and I'm on nights!"),
        Arguments.of("I'm on nights", "I work as a nurse, and I'm on nights!"),
        Arguments.of("expert. I work", "I am not an expert. I work as a nurse, and I'm on nights!"),
        Arguments.of("we start", "Can we start?"));
  }

  @ParameterizedTest
  @MethodSource("quotes")
  void shouldGiveTheWholeSentencesOfAQuote(String quote, String expected) {
    // when
    var sentences = OwnWords.of(MESSAGE).sentencesAround(quote);

    // then
    assertThat(sentences).contains(expected);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "I am not... an expert.",
        "I am not\u2026 an expert.",
        "I would not call myself e.g. an expert.",
        "Nobody at St. Mary would call me an expert.",
        "I never said, approx. a year ago, that I am an expert."
      })
  void shouldNotCutANegationOffAtAnAbbreviationOrEllipsis(String message) {
    // when
    var sentences = OwnWords.of(message).sentencesAround("an expert");

    // then
    assertThat(sentences).contains(message);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        " ",
        "I am a pilot",
        "I am a robot",
        "on nights! Can we start?",
        "i work as a nurse",
        "a doctor"
      })
  void shouldNotFindWordsThatTheLearnerDidNotSay(String quote) {
    // when
    var sentences = OwnWords.of(MESSAGE).sentencesAround(quote);

    // then
    assertThat(sentences).isEmpty();
  }

  @Test
  void shouldTakeACodeBlockWithoutAnEndAsCodeToTheEnd() {
    // when
    var sentences = OwnWords.of("Look:\n~~~\nI am a robot.").sentencesAround("I am a robot");

    // then
    assertThat(sentences).isEmpty();
  }

  @Test
  void shouldFindWordsThatTheModelSawEscaped() {
    // when
    var sentences = OwnWords.of("I like R&D.").sentencesAround("I like R&amp;D");

    // then
    assertThat(sentences).contains("I like R&D.");
  }
}
