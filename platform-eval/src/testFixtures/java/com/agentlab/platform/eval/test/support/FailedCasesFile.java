package com.agentlab.platform.eval.test.support;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.EvalReport;

import lombok.NoArgsConstructor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;

@NoArgsConstructor(access = PRIVATE)
public final class FailedCasesFile {

  public static final String NAME = "failed-cases.txt";

  public static void clear(Path dir) {
    try {
      Files.deleteIfExists(dir.resolve(NAME));
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot clear the failed cases in " + dir, e);
    }
  }

  public static void write(Path dir, EvalReport report) {
    var ids =
        report.results().stream()
            .filter(result -> !result.passed())
            .map(CaseResult::evalCase)
            .map(evalCase -> evalCase.id() + "\n")
            .collect(Collectors.joining());
    try {
      Files.createDirectories(dir);
      Files.writeString(dir.resolve(NAME), ids);
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot write the failed cases to " + dir, e);
    }
  }
}
