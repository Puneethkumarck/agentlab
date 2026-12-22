package com.agentlab.coach.domain.episode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.coach.domain.exceptions.InvalidRecallException;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class RecallQueryTest {

  @Test
  void shouldLookForTheWordsWithoutTheSpaceAroundThem() {
    // when
    var query = new RecallQuery(" gusts\n");

    // then
    assertThat(query.words()).isEqualTo("gusts");
  }

  static Stream<Arguments> wrongQueries() {
    return Stream.of(
        Arguments.of(" ", "The query must have 1 to 300 characters, and has 0"),
        Arguments.of("g".repeat(301), "The query must have 1 to 300 characters, and has 301"));
  }

  @ParameterizedTest
  @MethodSource("wrongQueries")
  void shouldRefuseNothingAndTooMuch(String words, String message) {
    // when / then
    assertThatThrownBy(() -> new RecallQuery(words))
        .isInstanceOf(InvalidRecallException.class)
        .hasMessage(message);
  }
}
