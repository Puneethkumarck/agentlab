package com.agentlab.coach.domain.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class SummaryTest {

  @ParameterizedTest
  @MethodSource
  void shouldSayWhatIsWrongWithItsText(String text, List<String> expected) {
    // when
    var problems = Summary.problems(text);

    // then
    assertThat(problems).isEqualTo(expected);
  }

  static Stream<Arguments> shouldSayWhatIsWrongWithItsText() {
    return Stream.of(
        Arguments.of("Ada reads the wind.", List.of()),
        Arguments.of("a".repeat(4_000), List.of()),
        Arguments.of(" \n", List.of("summary is blank")),
        Arguments.of("a".repeat(4_001), List.of("summary has 4001 characters; 4000 is the most")));
  }

  @Test
  void shouldRefuseAWrongTextAndASummaryOfNothing() {
    // when / then
    assertThatThrownBy(() -> new Summary("", 1)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new Summary("Ada reads the wind.", 0))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
