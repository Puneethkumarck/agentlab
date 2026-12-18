package com.agentlab.research.test.recording;

import static com.agentlab.research.test.fixtures.RecordingTestFixtures.fileNames;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.recording.ModelRecordings;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

class RecordingsTest {

  private static final Path DIR = Path.of("src/businessTest/resources/recordings");
  private static final Pattern ACCOUNT =
      Pattern.compile(
          "sk-ant-|x-api-key|anthropic-organization-id|request-id|\\breq_[A-Za-z0-9]",
          Pattern.CASE_INSENSITIVE);

  @Test
  void shouldHoldOneRecordingPerScenario() throws IOException {
    // when
    var files = fileNames(DIR);

    // then
    assertThat(files)
        .containsExactlyInAnyOrderElementsOf(
            Arrays.stream(RecordedScenario.values()).map(s -> s.id() + ".json").toList());
  }

  @Test
  void shouldNameItsScenarioAndQuestionAndReplyWithAFinalAnswer() throws IOException {
    for (var scenario : RecordedScenario.values()) {
      // when
      var recording = ModelRecordings.load(DIR.resolve(scenario.id() + ".json"));

      // then
      assertThat(recording.scenario()).isEqualTo(scenario.id());
      assertThat(recording.question()).isEqualTo(scenario.question());
      assertThat(RecordingCheck.tools(recording.replies().getLast()))
          .containsExactly(RecordingCheck.FINAL_ANSWER);
    }
  }

  @Test
  void shouldHoldNothingThatIdentifiesTheAccount() throws IOException {
    for (var scenario : RecordedScenario.values()) {
      // when
      var text = Files.readString(DIR.resolve(scenario.id() + ".json"));

      // then
      assertThat(ACCOUNT.matcher(text).find()).as(scenario.id()).isFalse();
    }
  }
}
