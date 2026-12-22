package com.agentlab.regulation.test.recording;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.recording.ModelRecording;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class RecordingsTest {

  private static final Path DIRECTORY = ScenarioFiles.COMMITTED.directory();
  private static final List<String> ALL_FILES =
      Arrays.stream(RecordedScenario.values())
          .map(scenario -> scenario.id() + ".json")
          .sorted()
          .toList();

  static Stream<String> committed() throws IOException {
    if (Files.notExists(DIRECTORY)) {
      return Stream.empty();
    }
    try (var files = Files.list(DIRECTORY)) {
      return files.map(file -> file.getFileName().toString()).sorted().toList().stream();
    }
  }

  static List<RecordedScenario> recorded() {
    return ScenarioFiles.COMMITTED.recorded();
  }

  @Test
  void shouldHoldAllRecordingsOrNone() throws IOException {
    // when
    var files = committed().toList();

    // then
    assertThat(files).containsExactlyElementsOf(files.isEmpty() ? List.of() : ALL_FILES);
  }

  @ParameterizedTest(allowZeroInvocations = true)
  @MethodSource("committed")
  void shouldHoldNothingThatIdentifiesTheAccount(String file) throws IOException {
    // when
    var text = Files.readString(DIRECTORY.resolve(file));

    // then
    assertThat(RecordingCheck.accountIn(text)).isEmpty();
  }

  @ParameterizedTest(allowZeroInvocations = true)
  @MethodSource("recorded")
  void shouldHoldTheScenariosQuestion(RecordedScenario scenario) {
    // when
    var recording = ScenarioFiles.COMMITTED.load(scenario);

    // then
    assertThat(recording)
        .extracting(ModelRecording::scenario, ModelRecording::question)
        .containsExactly(scenario.id(), scenario.question());
  }
}
