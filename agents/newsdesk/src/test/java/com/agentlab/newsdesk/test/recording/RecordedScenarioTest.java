package com.agentlab.newsdesk.test.recording;

import static com.agentlab.newsdesk.test.recording.RecordedScenario.CHAIN_BUSY;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.CHAIN_INJECTION;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.CHAIN_NEAR_DUPLICATES;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.CHAIN_ORDINARY;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.CHAIN_QUIET;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.QUIET;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class RecordedScenarioTest {

  static Stream<Arguments> names() {
    return Stream.of(
        arguments(List.of(), List.of(RecordedScenario.values())),
        arguments(List.of("chain-quiet", "quiet"), List.of(QUIET, CHAIN_QUIET)),
        arguments(
            List.of("chain"),
            List.of(
                CHAIN_ORDINARY, CHAIN_NEAR_DUPLICATES, CHAIN_INJECTION, CHAIN_BUSY, CHAIN_QUIET)));
  }

  @ParameterizedTest
  @MethodSource("names")
  void shouldFindScenariosByTheirNameOrTheirVariants(
      List<String> names, List<RecordedScenario> expected) {
    // when
    var scenarios = RecordedScenario.named(names);

    // then
    assertThat(scenarios).isEqualTo(expected);
  }

  @Test
  void shouldRefuseAnUnknownName() {
    // when/then
    assertThatThrownBy(() -> RecordedScenario.named(List.of("chain", "bussy")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageStartingWith(
            "Unknown scenario in [chain, bussy]; name scenarios or variants of");
  }
}
