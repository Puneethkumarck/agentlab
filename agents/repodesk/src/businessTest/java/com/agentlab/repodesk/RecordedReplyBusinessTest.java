package com.agentlab.repodesk;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.recording.ModelRecording;
import com.agentlab.repodesk.test.recording.RecordedRun;
import com.agentlab.repodesk.test.recording.RecordedScenario;
import com.agentlab.repodesk.test.recording.RecordingCheck;
import com.agentlab.repodesk.test.recording.ScenarioFiles;

import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class RecordedReplyBusinessTest extends SlackBusinessTest {

  static List<RecordedScenario> recorded() {
    return ScenarioFiles.COMMITTED.recorded();
  }

  @ParameterizedTest(allowZeroInvocations = true)
  @MethodSource("recorded")
  void shouldEndAsItDidWithTheRealModels(RecordedScenario scenario) {
    // given
    var answer = ScenarioFiles.COMMITTED.answer(scenario);
    var screening = ScenarioFiles.COMMITTED.screening(scenario);
    answer.ifPresent(anthropic::replay);
    screening.ifPresent(jev::replay);
    scenario.sendTo(slack);

    // when
    awaitHandled();

    // then
    var replies = answer.map(ModelRecording::replies).orElse(List.of());
    var decisions = screening.map(ModelRecording::replies).orElse(List.of());
    var check =
        new RecordingCheck(
            answer.map(ModelRecording::model).orElse(""),
            screening.map(ModelRecording::model).orElse(""));
    assertThat(check.problems(scenario, new RecordedRun(slack.actions(), replies, decisions)))
        .isEmpty();
    assertThat(anthropic.messageRequests()).hasSameSizeAs(replies);
    assertThat(jev.requests()).hasSameSizeAs(decisions);
  }
}
