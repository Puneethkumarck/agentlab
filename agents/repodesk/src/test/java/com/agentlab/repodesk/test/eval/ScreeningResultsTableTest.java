package com.agentlab.repodesk.test.eval;

import static com.agentlab.repodesk.test.fixtures.EvalFixtures.ignored;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.screened;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.screening;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScreeningResultsTableTest {

  private static final LocalDate DAY = LocalDate.parse("2026-03-05");

  @TempDir private Path folder;

  @Test
  void shouldReplaceTheRowAndListOnlyTheWrongDecisionsOfTheLastRun() throws IOException {
    // given
    var file = folder.resolve("screening-results.md");
    ScreeningResultsTable.write(
        file, screening(ignored(2), screened("old", "IGNORE", "ANSWER")), DAY);

    // when
    ScreeningResultsTable.write(
        file,
        screening(
            ignored(2),
            screened("1", "IGNORE", "OFFER"),
            screened("2", "ANSWER", "IGNORE"),
            screened("3", "OFFER", "OFFER")),
        DAY);

    // then
    assertThat(Files.readAllLines(file).stream().filter(line -> line.contains("jev")))
        .containsExactly(
            "| jev-1.16.0 | v1 | 0/3 | 1/3 | 1/1 | 0/1 | 0 / 1 / 0 | 0 | 0.000021 | 120 ms |"
                + " 2026-03-05 |",
            "| jev-1.16.0 | v1 | 1 | IGNORE | OFFER | 0.60 | 0.30 |",
            "| jev-1.16.0 | v1 | 2 | ANSWER | IGNORE | 0.30 | 0.10 |");
  }
}
