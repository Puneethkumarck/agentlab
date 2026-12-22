package com.agentlab.regulation.test.recording;

import static com.agentlab.regulation.test.recording.RecordedScenario.DEFINED_TERM;
import static com.agentlab.regulation.test.recording.RecordedScenario.NOT_FOUND;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class RecordedScenarioTest {

  @Test
  void shouldTakeAllWithoutAName() {
    // when
    var scenarios = RecordedScenario.named();

    // then
    assertThat(scenarios).containsExactly(RecordedScenario.values());
  }

  @Test
  void shouldTakeTheNamedOnesOnce() {
    // when
    var scenarios = RecordedScenario.named("not-found", "defined-term", "not-found");

    // then
    assertThat(scenarios).containsExactly(NOT_FOUND, DEFINED_TERM);
  }

  @Test
  void shouldListTheScenariosForAnUnknownName() {
    // when / then
    assertThatThrownBy(() -> RecordedScenario.named("refusal"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "Unknown scenario in [refusal]; the scenarios are [direct-answer, followed-reference,"
                + " defined-term, not-found, poisoned-provision, search-direct-answer,"
                + " one-search-direct-answer]");
  }
}
