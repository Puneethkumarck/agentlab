package com.agentlab.regulation.test.eval;

import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.runs;
import static com.agentlab.regulation.test.fixtures.EvalFixtures.evalCase;
import static com.agentlab.regulation.test.fixtures.EvalFixtures.keyed;
import static com.agentlab.regulation.test.fixtures.EvalFixtures.measured;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.CaseResult.ModelSwitch;
import com.agentlab.platform.eval.CaseResult.ModelSwitch.Status;
import com.agentlab.platform.eval.EvalReport;
import com.agentlab.regulation.test.eval.KeyedQuestion.Kind;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AnswerResultsTableTest {

  @TempDir private Path folder;

  @Test
  void shouldGiveTheRunOneRowAndEachQuestionAnother() throws IOException {
    // given
    var key =
        new AnswerKey(
            Map.of(
                "one", keyed(Kind.DIRECT, false, "lantern:1"),
                "two", keyed(Kind.SECOND_PROVISION, true, "lantern:1", "lantern:2"),
                "three", keyed(Kind.NOT_FOUND, false)));
    var report =
        new EvalReport(
            "regulation",
            "opus",
            "search",
            List.of(
                new CaseResult(evalCase("one", "ANSWERED"), measured("0.10", 1_000, 10), List.of()),
                new CaseResult(
                    evalCase("two", "ANSWERED"),
                    measured("0.20", 9_000, 40),
                    List.of("must cite: lantern:2", "path: a | b")),
                new CaseResult(
                    evalCase("three", "NOT_FOUND"),
                    measured("0.03", 2_000, 20),
                    List.of(),
                    null,
                    Map.of(),
                    new ModelSwitch(Status.NOT_RERUN, BigDecimal.ZERO))));
    var calls = Map.of("one", 2, "two", 6, "three", 3);
    var file = folder.resolve("results.md");

    // when
    AnswerResultsTable.write(
        file, report, key, calls, new BigDecimal("0.5"), LocalDate.parse("2026-12-22"));

    // then
    assertThat(Files.readString(file))
        .contains(
            "| opus | search | 2/3 (67%) | 0/1 (0%) | 0 | - | 1 | 0.1100 | 0.5000 | 3 | 2000 | 9000 | 20.0 s | 2026-12-22 |",
            "| opus | search | one | direct | no | yes | no | 0.1000 | 2 | 1000 | 10.0 s | - |",
            "| opus | search | two | second-provision | yes | no | no | 0.2000 | 6 | 9000 | 40.0 s | must cite: lantern:2; path: a / b |",
            "| opus | search | three | not-found | no | yes | yes | 0.0300 | 3 | 2000 | 20.0 s | - |");
  }

  @ParameterizedTest
  @CsvSource({"GRAPH, 1", "LANGGRAPH, 1", "SEARCH, 0"})
  void shouldCountTheQuestionsThatUsedTheGraph(EvalVariant variant, long expected) {
    // given
    var results = runs(variant, List.of("direct")).getFirst().results();

    // when
    var used =
        results.stream()
            .filter(result -> result.evalCase().id().equals("direct"))
            .filter(result -> AnswerResultsTable.usedTheGraph(variant, result))
            .count();

    // then
    assertThat(used).isEqualTo(expected);
  }

  @Test
  void shouldKeepOneRowForEachModelAndVariantOfTheCommittedTable() throws IOException {
    // given
    var committed = Files.readString(Path.of("evals/results.md"));

    // when
    var summaries =
        committed.lines().filter(line -> line.startsWith("| Model | Variant | All")).toList();

    // then
    assertThat(summaries).containsExactly(AnswerResultsTable.summaryHeader());
  }
}
