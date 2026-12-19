package com.agentlab.platform.eval.test.support;

import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.answered;
import static com.agentlab.platform.eval.test.fixtures.RerunFixtures.onPrimary;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.EvalReport;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FailedCasesFileTest {

  private static final CaseResult PASSED =
      new CaseResult(answered("rate-nok"), onPrimary("0.01"), List.of());
  private static final CaseResult FAILED =
      new CaseResult(answered("wiki-page"), onPrimary("0.01"), List.of("no citation"));
  private static final CaseResult ALSO_FAILED =
      new CaseResult(answered("weather-oslo"), onPrimary("0.01"), List.of("no tool", "no fact"));

  @TempDir Path dir;

  @Test
  void shouldWriteTheIdOfEachFailedCaseOnItsOwnLine() {
    // given
    var report = new EvalReport("research", "m", "framework", List.of(FAILED, PASSED, ALSO_FAILED));

    // when
    FailedCasesFile.write(dir.resolve("framework"), report);

    // then
    assertThat(dir.resolve("framework/failed-cases.txt")).hasContent("wiki-page\nweather-oslo\n");
  }

  @Test
  void shouldWriteAnEmptyFileWhenEveryCasePassed() {
    // given
    var report = new EvalReport("research", "m", "framework", List.of(PASSED));

    // when
    FailedCasesFile.write(dir, report);

    // then
    assertThat(dir.resolve("failed-cases.txt")).isEmptyFile();
  }

  @Test
  void shouldClearTheFileOfAnEarlierRun() {
    // given
    FailedCasesFile.write(dir, new EvalReport("research", "m", "framework", List.of(FAILED)));

    // when
    FailedCasesFile.clear(dir);

    // then
    assertThat(dir).isEmptyDirectory();
  }

  @Test
  void shouldClearNothingWhenNoRunWroteTheDirectoryYet() {
    // when
    FailedCasesFile.clear(dir.resolve("framework"));

    // then
    assertThat(dir.resolve("framework")).doesNotExist();
  }
}
