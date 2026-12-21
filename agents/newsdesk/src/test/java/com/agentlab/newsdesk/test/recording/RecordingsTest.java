package com.agentlab.newsdesk.test.recording;

import static com.agentlab.newsdesk.test.fixtures.RecordingTestFixtures.fileNames;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.platform.test.recording.ModelRecording;
import com.agentlab.platform.test.recording.ModelRecordings;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class RecordingsTest {

  private static final Path DIR = Path.of("src/businessTest/resources/recordings");
  private static final Pattern ACCOUNT =
      Pattern.compile(
          "sk-ant-|x-api-key|anthropic-organization-id|request-id|\\breq_[A-Za-z0-9]",
          Pattern.CASE_INSENSITIVE);

  static Stream<RecordedScenario> recorded() {
    return RecordedScenario.named(List.of()).stream()
        .filter(scenario -> scenario.variant() != Variant.PARALLEL);
  }

  @Test
  void shouldHoldOneRecordingPerScenario() {
    // given
    var expected = recorded().map(scenario -> scenario.id() + ".json").toList();

    // when
    var files = fileNames(DIR);

    // then
    assertThat(files).containsExactlyInAnyOrderElementsOf(expected);
  }

  @ParameterizedTest
  @MethodSource("recorded")
  void shouldRecordItsScenariosQuestion(RecordedScenario scenario) {
    // when
    var recording = ModelRecordings.load(DIR.resolve(scenario.id() + ".json"));

    // then
    assertThat(recording)
        .isEqualTo(
            ModelRecording.of(
                scenario.id(),
                scenario.question(),
                recording.recordedAt(),
                recording.requests(),
                recording.replies()));
  }

  @ParameterizedTest
  @MethodSource("recorded")
  void shouldHoldNothingThatIdentifiesTheAccount(RecordedScenario scenario) throws IOException {
    // when
    var text = Files.readString(DIR.resolve(scenario.id() + ".json"));

    // then
    assertThat(ACCOUNT.matcher(text).find()).isFalse();
  }
}
