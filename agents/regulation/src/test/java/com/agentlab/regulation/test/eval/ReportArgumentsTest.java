package com.agentlab.regulation.test.eval;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ReportArgumentsTest {

  @Test
  void shouldReadTheRunsAndTheFile() {
    // when
    var arguments =
        ReportArguments.parse(List.of("--before=a,b", "--after=c", "--file=evals/report.md"));

    // then
    assertThat(arguments)
        .isEqualTo(
            new ReportArguments(
                List.of(Path.of("a"), Path.of("b")),
                List.of(Path.of("c")),
                Path.of("evals/report.md")));
  }

  @Test
  void shouldTakeNoEarlierRuns() {
    // when
    var arguments = ReportArguments.parse(List.of("--after=c", "--file=report.md"));

    // then
    assertThat(arguments.before()).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"--file=report.md", "--after=c", "--after=,"})
  void shouldAskForTheLaterRunsAndTheFile(String only) {
    // when / then
    assertThatThrownBy(() -> ReportArguments.parse(List.of(only)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "Name the runs and the file: [--before=<run>,<run>] --after=<run>,<run> --file=<file>");
  }

  @Test
  void shouldRefuseAnUnknownArgument() {
    // when / then
    assertThatThrownBy(() -> ReportArguments.parse(List.of("--after=c", "--files=report.md")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Unknown argument --files=report.md");
  }
}
