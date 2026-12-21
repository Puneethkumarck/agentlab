package com.agentlab.repodesk;

import static com.agentlab.repodesk.test.fixtures.RecordingTestFixtures.scriptedFiles;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.platform.test.recording.ModelRecording;
import com.agentlab.repodesk.test.recording.RecordedRun;
import com.agentlab.repodesk.test.recording.RecordedScenario;
import com.agentlab.repodesk.test.recording.RecordingCheck;
import com.agentlab.repodesk.test.recording.ScenarioFiles;

import java.io.IOException;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class RecordedReplyBusinessTest extends SlackBusinessTest {

  static Stream<Arguments> recorded() throws IOException {
    return Stream.of(ScenarioFiles.COMMITTED, scriptedFiles())
        .flatMap(files -> files.recorded().stream().map(scenario -> arguments(scenario, files)));
  }

  @ParameterizedTest
  @MethodSource("recorded")
  void shouldEndAsItDidWhenItWasRecorded(RecordedScenario scenario, ScenarioFiles files) {
    // given
    var answer = files.answer(scenario);
    var screening = files.screening(scenario);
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
