package com.agentlab.repodesk.test.recording;

import static com.agentlab.repodesk.test.recording.RecordedScenario.FOLLOW_UP;
import static com.agentlab.repodesk.test.recording.RecordedScenario.NOT_FOUND;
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
  void shouldTakeTheNamedOnes() {
    // when
    var scenarios = RecordedScenario.named("not-found", "follow-up");

    // then
    assertThat(scenarios).containsExactly(NOT_FOUND, FOLLOW_UP);
  }

  @Test
  void shouldListTheScenariosForAnUnknownName() {
    // when / then
    assertThatThrownBy(() -> RecordedScenario.named("offer"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "Unknown scenario in [offer]; the scenarios are [code-question, status-question,"
                + " follow-up, not-found, screened-question, screened-chat]");
  }
}
