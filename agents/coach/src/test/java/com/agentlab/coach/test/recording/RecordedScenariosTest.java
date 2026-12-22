package com.agentlab.coach.test.recording;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.coach.test.eval.Scenario;

import java.util.List;

import org.junit.jupiter.api.Test;

class RecordedScenariosTest {

  @Test
  void shouldTakeAllWithoutAName() {
    // when
    var scenarios = RecordedScenarios.COMMITTED.named(List.of());

    // then
    assertThat(scenarios)
        .extracting(Scenario::id)
        .containsExactly(
            "concept-read",
            "fact-remembered",
            "older-turns-summarised",
            "last-session-recalled",
            "answer-marked",
            "instruction-in-article");
  }

  @Test
  void shouldTakeTheNamedOnes() {
    // when
    var scenarios = RecordedScenarios.COMMITTED.named(List.of("answer-marked"));

    // then
    assertThat(scenarios).extracting(Scenario::id).containsExactly("answer-marked");
  }

  @Test
  void shouldListTheScenariosForAnUnknownName() {
    // when / then
    assertThatThrownBy(() -> RecordedScenarios.COMMITTED.named(List.of("offer")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "Unknown scenario in [offer]; the scenarios are [concept-read, fact-remembered,"
                + " older-turns-summarised, last-session-recalled, answer-marked,"
                + " instruction-in-article]");
  }
}
