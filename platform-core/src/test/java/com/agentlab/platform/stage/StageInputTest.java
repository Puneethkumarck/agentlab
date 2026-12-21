package com.agentlab.platform.stage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class StageInputTest {

  static Stream<Arguments> inputs() {
    return Stream.of(
        arguments(StageInput.items(List.of(1, 2, 12)), "items=1,2,12"),
        arguments(StageInput.stories(List.of(3)), "stories=3"),
        arguments(StageInput.drafts(List.of(2)), "drafts=2"));
  }

  @ParameterizedTest
  @MethodSource("inputs")
  void shouldWriteItsKindAndNumbers(StageInput input, String expected) {
    // when
    var written = input.toString();

    // then
    assertThat(written).isEqualTo(expected);
  }
}
