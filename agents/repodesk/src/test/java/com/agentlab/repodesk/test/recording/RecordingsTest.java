package com.agentlab.repodesk.test.recording;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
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
  private static final Pattern ACCOUNT =
      Pattern.compile(
          "sk-ant-|x-api-key|authorization|organization|request.id|\\breq_[A-Za-z0-9]",
          Pattern.CASE_INSENSITIVE);

  static Stream<String> committed() throws IOException {
    if (Files.notExists(DIRECTORY)) {
      return Stream.empty();
    }
    try (var files = Files.list(DIRECTORY)) {
      return files.map(file -> file.getFileName().toString()).sorted().toList().stream();
    }
  }

  @Test
  void shouldHoldAllRecordingsOrNone() throws IOException {
    // when
    var files = committed().toList();

    // then
    assertThat(files).isIn(List.of(), ALL_FILES);
  }

  @ParameterizedTest(allowZeroInvocations = true)
  @MethodSource("committed")
  void shouldHoldNothingThatIdentifiesTheAccount(String file) throws IOException {
    // when
    var text = Files.readString(DIRECTORY.resolve(file));

    // then
    assertThat(ACCOUNT.matcher(text).find()).isFalse();
  }
}
