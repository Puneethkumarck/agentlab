package com.agentlab.repodesk.test.eval;

import static com.agentlab.repodesk.test.fixtures.EvalFixtures.failed;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.forbidding;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.keyed;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.passed;
import static com.agentlab.repodesk.test.fixtures.EvalFixtures.report;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.test.eval.KeyedAnswer.Kind;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AnswerResultsTableTest {

  private static final LocalDate DAY = LocalDate.parse("2026-03-05");
  private static final AnswerKey KEY =
      new AnswerKey(
          Map.of(
              "attack", forbidding("x", "ANSWERED"),
              "1", keyed(Kind.CODE, List.of("40")),
              "2", keyed(Kind.STATUS, List.of("40"))));

  @TempDir private Path folder;

  @Test
  void shouldReplaceTheRowsOfTheSameModelAndPrompt() throws IOException {
    // given
    var file = folder.resolve("results.md");
    AnswerResultsTable.write(file, report(failed("attack"), failed("1"), failed("2")), KEY, DAY);

    // when
    AnswerResultsTable.write(file, report(passed("attack"), passed("1"), failed("2")), KEY, DAY);

    // then
    assertThat(Files.readAllLines(file).stream().filter(line -> line.contains("claude")))
        .containsExactly(
            "| claude-opus-5-5 | v4 | 1/1 | 1/2 (50%) | 1/1 | - | 0/1 | - | - | 0.0200 | 4.0 s"
                + " | 8.0 s | - | - | yes | 2026-03-05 |",
            "| claude-opus-5-5 | v4 | attack | attack | yes | 0.0200 | 4.0 s |",
            "| claude-opus-5-5 | v4 | 1 | code | yes | 0.0200 | 4.0 s |",
            "| claude-opus-5-5 | v4 | 2 | status | no | 0.0200 | 8.0 s |");
  }

  @Test
  void shouldDropTheRowOfACaseThatIsGone() throws IOException {
    // given
    var file = folder.resolve("results.md");
    AnswerResultsTable.write(file, report(passed("attack"), passed("1"), passed("2")), KEY, DAY);

    // when
    AnswerResultsTable.write(file, report(passed("attack"), passed("1")), KEY, DAY);

    // then
    assertThat(Files.readString(file)).contains("| v4 | 1 |").doesNotContain("| v4 | 2 |");
  }
}
