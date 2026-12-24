package com.agentlab.regulation.test.eval;

import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.SETTINGS;
import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.endedInAnError;
import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.savedRun;
import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.threeSavedRuns;
import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.withJapan;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RepeatedRunsTest {

  private static final Path LANTERN = Path.of("src/test/resources/evals-to-compare");

  @TempDir private Path directory;
  private final AnswerEval eval = new AnswerEval(LANTERN, Path.of("src/testFixtures/corpus"));

  @Test
  void shouldWriteTheReportFromSavedRuns() {
    // given
    var before = threeSavedRuns(directory.resolve("before"), SETTINGS, 4);
    var after = threeSavedRuns(directory.resolve("after"), withJapan(), 5);
    var file = directory.resolve("report.md");

    // when
    eval.report(before, after, file);

    // then
    assertThat(file)
        .content()
        .contains(
            "Acts held before: lantern 2026-01-31. Acts held now: lantern 2026-01-31, bell 2026-01-31.",
            "Runs from before: run-1, run-2, run-3.",
            "| run-1 | 2026-12-22 | 5 | 0.1000 |",
            "In all 0.3000 USD.",
            "| first | 3 | 0 | 0 |",
            "| harder | 1 | 0 | 0 |",
            "| Japan | 1 | - | 0 |",
            "| bell-before-sale | near-miss | no | 0/3 |");
  }

  @Test
  void shouldRefuseAQuestionWithTwoResults() {
    // given
    var after = new ArrayList<>(threeSavedRuns(directory.resolve("after"), withJapan(), 5));
    after.set(2, savedRun(directory.resolve("short"), EvalVariant.GRAPH, withJapan(), 4));

    // when / then
    assertThatThrownBy(() -> eval.report(List.of(), after, directory.resolve("report.md")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "Every question needs the same number of results, 3 here, but these have fewer: {bell-before-sale=2}");
  }

  @Test
  void shouldRefuseRunsWithDifferentActs() {
    // given
    var after = new ArrayList<>(threeSavedRuns(directory.resolve("after"), withJapan(), 5));
    var settings = new HashMap<>(withJapan());
    settings.put("acts", SETTINGS.get("acts"));
    after.set(2, savedRun(directory.resolve("old"), EvalVariant.GRAPH, settings, 5));

    // when / then
    assertThatThrownBy(() -> eval.report(List.of(), after, directory.resolve("report.md")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "The run in %s does not belong to the others: acts was lantern 2026-01-31, is lantern 2026-01-31, bell 2026-01-31"
                .formatted(directory.resolve("old")));
  }

  @Test
  void shouldTakeOneResultOfEachQuestion() {
    // given
    var after = threeSavedRuns(directory.resolve("after"), withJapan(), 5).subList(0, 1);
    var file = directory.resolve("report.md");

    // when
    eval.report(List.of(), after, file);

    // then
    assertThat(file).content().contains("| bell-before-sale | near-miss | no | 0/1 |");
  }

  @Test
  void shouldRefuseEarlierRunsThatDifferAmongThemselves() {
    // given
    var after = threeSavedRuns(directory.resolve("after"), withJapan(), 5);
    var before = new ArrayList<>(threeSavedRuns(directory.resolve("before"), SETTINGS, 4));
    before.set(2, savedRun(directory.resolve("other"), EvalVariant.GRAPH, withJapan(), 4));

    // when / then
    assertThatThrownBy(() -> eval.report(before, after, directory.resolve("report.md")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "The run in %s does not belong to the others: acts was lantern 2026-01-31, bell 2026-01-31, is lantern 2026-01-31; answers was v2, is v1"
                .formatted(directory.resolve("other")));
  }

  @Test
  void shouldRefuseEarlierRunsOfAnotherVariant() {
    // given
    var after = threeSavedRuns(directory.resolve("after"), withJapan(), 5);
    var before = List.of(savedRun(directory.resolve("search"), EvalVariant.SEARCH, SETTINGS, 4));

    // when / then
    assertThatThrownBy(() -> eval.report(before, after, directory.resolve("report.md")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "The run in %s was made with search on claude-opus-5-5, the later ones with graph on claude-opus-5-5"
                .formatted(directory.resolve("search")));
  }

  @Test
  void shouldRefuseARunWithAQuestionThatEndedInAnError() {
    // given
    var after = threeSavedRuns(directory.resolve("after"), withJapan(), 5);
    endedInAnError(after.getFirst());

    // when / then
    assertThatThrownBy(() -> eval.report(List.of(), after, directory.resolve("report.md")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "The questions [record] of the run in %s ended in an error; go on with that run"
                .formatted(after.getFirst()));
  }

  @Test
  void shouldRefuseLaterRunsThatLackAnEarlierQuestion() {
    // given
    var before = threeSavedRuns(directory.resolve("before"), SETTINGS, 4);
    var after = threeSavedRuns(directory.resolve("after"), withJapan(), 3);

    // when / then
    assertThatThrownBy(() -> eval.report(before, after, directory.resolve("report.md")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("The later runs lack questions of the earlier ones: [seller-far-away]");
  }

  @Test
  void shouldRefuseARunNamedTwice() {
    // given
    var after = new ArrayList<>(threeSavedRuns(directory.resolve("after"), withJapan(), 5));
    after.set(2, after.getFirst());

    // when / then
    assertThatThrownBy(() -> eval.report(List.of(), after, directory.resolve("report.md")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("A run is named twice in " + after);
  }

  @Test
  void shouldRefuseAFolderWithoutARun() {
    // given
    var after = List.of(directory.resolve("nothing"));

    // when / then
    assertThatThrownBy(() -> eval.report(List.of(), after, directory.resolve("report.md")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("No saved run in " + directory.resolve("nothing"));
  }
}
