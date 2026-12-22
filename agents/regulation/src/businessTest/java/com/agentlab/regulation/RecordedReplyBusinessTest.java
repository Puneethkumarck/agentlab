package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.RecordingTestFixtures.scriptedFiles;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.platform.model.AgentModelProperties;
import com.agentlab.regulation.test.recording.RecordedRun;
import com.agentlab.regulation.test.recording.RecordedScenario;
import com.agentlab.regulation.test.recording.RecordedScenario.Setting;
import com.agentlab.regulation.test.recording.RecordingCheck;
import com.agentlab.regulation.test.recording.ScenarioFiles;

import java.io.IOException;
import java.util.stream.Stream;

import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestInstance.Lifecycle;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;

@TestInstance(Lifecycle.PER_CLASS)
abstract class RecordedReplyBusinessTest extends BusinessTest {

  private final Setting setting;

  @Autowired private AgentModelProperties model;

  protected RecordedReplyBusinessTest(int port, Setting setting) {
    super(port);
    this.setting = setting;
  }

  Stream<Arguments> recorded() throws IOException {
    return Stream.of(ScenarioFiles.COMMITTED, scriptedFiles())
        .flatMap(files ->
            files.recorded().stream()
                .filter(scenario -> scenario.setting() == setting)
                .map(scenario -> arguments(scenario, files)));
  }

  @ParameterizedTest
  @MethodSource("recorded")
  void shouldEndAsItDidWhenItWasRecorded(RecordedScenario scenario, ScenarioFiles files) {
    // given
    var recording = files.load(scenario);
    anthropic.replay(recording);

    // when
    var run = new RecordedRun(ask(scenario.question()), recording.replies());

    // then
    assertThat(new RecordingCheck(model.pinnedId()).problems(scenario, run)).isEmpty();
    assertThat(run.claims()).isEqualTo(run.claimsOfTheModel());
    assertThat(anthropic.messageRequests()).hasSameSizeAs(recording.replies());
  }
}
