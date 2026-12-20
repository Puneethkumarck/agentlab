package com.agentlab.repodesk.test.recording;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.recording.ModelRecording;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class RecordingsTest {

  private static final Path DIRECTORY = ScenarioFiles.COMMITTED.directory();
  private static final List<String> ALL_FILES =
      Arrays.stream(RecordedScenario.values())
          .flatMap(scenario -> scenario.fileNames().stream())
          .sorted()
          .toList();

  static Stream<String> committed() throws IOException {
    if (Files.notExists(DIRECTORY)) {
      return Stream.empty();
    }
    try (var files = Files.list(DIRECTORY)) {
      return files
          .map(file -> file.getFileName().toString())
          .filter(file -> file.endsWith(".json"))
          .sorted()
          .toList()
          .stream();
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
  void shouldHoldTheScenariosMessage(RecordedScenario scenario) {
    // given
    var files = ScenarioFiles.COMMITTED;

    // when
    var recordings = Stream.of(files.answer(scenario), files.screening(scenario));

    // then
    assertThat(recordings.flatMap(Optional::stream))
        .extracting(ModelRecording::question)
        .containsOnly(scenario.text());
  }
}
