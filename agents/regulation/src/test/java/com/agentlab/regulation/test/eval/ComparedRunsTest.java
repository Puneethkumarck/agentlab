package com.agentlab.regulation.test.eval;

import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.SETTINGS;
import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.savedRun;
import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.savedRunOf;
import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.savedRunOnJapan;
import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.threeSavedRunsOfEachVariant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.eval.EvalDatasets;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ComparedRunsTest {

  private static final Path LANTERN = Path.of("src/test/resources/evals-to-compare");

  @TempDir private Path directory;
  private final AnswerEval eval = new AnswerEval(LANTERN, Path.of("src/testFixtures/corpus"));

  @Test
  void shouldWriteTheComparisonWithTheActsAndTheDay() {
    // given
    var folders = threeSavedRunsOfEachVariant(directory);
    var file = directory.resolve("comparison.md");

    // when
    eval.compare(folders, file);

    // then
    assertThat(file)
        .content()
        .contains(
            "claude-opus-5-5",
            "lantern 2026-01-31",
            "2026-12-22",
            "| langgraph | 0/4 (0%) | 0/2 (0%) |",
            "| langgraph | 0/3 (0%) | 0/1 (0%) | 0, 0, 0 |",
            "| langgraph | 0/1 (0%) | 0/1 (0%) | 0, 0, 0 |");
  }

  @Test
  void shouldRefuseAVariantWithTwoRuns() {
    // given
    var folders = threeSavedRunsOfEachVariant(directory).subList(1, 24);
    var file = directory.resolve("comparison.md");

    // when / then
    assertThatThrownBy(() -> eval.compare(folders, file))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "The comparison takes 3 runs of the first questions of each variant, but got 2 of one-search");
    assertThat(Files.exists(file)).isFalse();
  }

  @Test
  void shouldRefuseAVariantWithTwoRunsOfTheHarderQuestions() {
    // given
    var folders = threeSavedRunsOfEachVariant(directory).subList(0, 23);
    var file = directory.resolve("comparison.md");

    // when / then
    assertThatThrownBy(() -> eval.compare(folders, file))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "The comparison takes 3 runs of the harder questions of each variant, but got 2 of"
                + " langgraph");
    assertThat(Files.exists(file)).isFalse();
  }

  @Test
  void shouldRefuseADatasetWithoutHarderQuestions() {
    // given
    var both = EvalDatasets.load(LANTERN.resolve("questions.yaml"));
    var first =
        new EvalDataset(
            both.agent(),
            both.threshold(),
            both.costCapUsd(),
            both.gate(),
            both.judge(),
            both.cases().subList(0, 3));
    var key = AnswerKey.load(LANTERN.resolve("must-cite.yaml"));
    var folders =
        threeSavedRunsOfEachVariant(directory).stream()
            .filter(folder -> !folder.getFileName().toString().contains("harder"))
            .toList();

    // when / then
    assertThatThrownBy(() -> ComparedRuns.of(folders, first, key))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "The comparison takes 3 runs of the harder questions of each variant, but got 0 of"
                + " one-search");
  }

  @Test
  void shouldRefuseARunWithQuestionsOfBothSets() {
    // given
    var folders = new ArrayList<>(threeSavedRunsOfEachVariant(directory));
    folders.set(14, savedRun(directory.resolve("both"), EvalVariant.GRAPH, SETTINGS, 4));

    // when / then
    assertThatThrownBy(() -> eval.compare(folders, directory.resolve("comparison.md")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "The run in %s holds first and harder questions; each set needs runs of its own"
                .formatted(directory.resolve("both")));
  }

  @Test
  void shouldRefuseARunOnJapansQuestions() {
    // given
    var folders = new ArrayList<>(threeSavedRunsOfEachVariant(directory));
    folders.add(savedRunOnJapan(directory.resolve("japan"), EvalVariant.GRAPH, SETTINGS));

    // when / then
    assertThatThrownBy(() -> eval.compare(folders, directory.resolve("comparison.md")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "The run in %s holds the Japan questions, which the variants are not compared on"
                .formatted(directory.resolve("japan")));
  }

  @Test
  void shouldRefuseARunWithoutAnAnswer() {
    // given
    var folders = new ArrayList<>(threeSavedRunsOfEachVariant(directory));
    folders.set(14, savedRun(directory.resolve("empty"), EvalVariant.GRAPH, SETTINGS, 0));

    // when / then
    assertThatThrownBy(() -> eval.compare(folders, directory.resolve("comparison.md")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("The run in %s has answered no question".formatted(directory.resolve("empty")));
  }

  @Test
  void shouldRefuseARunNamedTwice() {
    // given
    var folders = new ArrayList<>(threeSavedRunsOfEachVariant(directory));
    folders.set(1, folders.getFirst().resolve("../one-search-1"));

    // when / then
    assertThatThrownBy(() -> eval.compare(folders, directory.resolve("comparison.md")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("A run is named twice in " + folders);
  }

  @Test
  void shouldRefuseAFolderWithoutARun() {
    // given
    var folders = new ArrayList<>(threeSavedRunsOfEachVariant(directory));
    folders.set(1, directory.resolve("nothing"));

    // when / then
    assertThatThrownBy(() -> eval.compare(folders, directory.resolve("comparison.md")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("No saved run in " + directory.resolve("nothing"));
  }

  @Test
  void shouldRefuseARunThatLacksAQuestion() {
    // given
    var folders = new ArrayList<>(threeSavedRunsOfEachVariant(directory));
    folders.set(14, savedRun(directory.resolve("broken"), EvalVariant.GRAPH, SETTINGS, 2));

    // when / then
    assertThatThrownBy(() -> eval.compare(folders, directory.resolve("comparison.md")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "The run in %s lacks the questions [interest]".formatted(directory.resolve("broken")));
  }

  @Test
  void shouldRefuseRunsWithOtherActs() {
    // given
    var folders = new ArrayList<>(threeSavedRunsOfEachVariant(directory));
    var settings = new HashMap<>(SETTINGS);
    settings.put("acts", "bell 2026-01-31");
    folders.set(14, savedRun(directory.resolve("bell"), EvalVariant.GRAPH, settings, 3));

    // when / then
    assertThatThrownBy(() -> eval.compare(folders, directory.resolve("comparison.md")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "The run in %s does not compare: acts was bell 2026-01-31, is lantern 2026-01-31"
                .formatted(directory.resolve("bell")));
  }

  @ParameterizedTest
  @ValueSource(strings = {"effort", "judge"})
  void shouldRefuseRunsWithAnotherSharedSetting(String name) {
    // given
    var folders = new ArrayList<>(threeSavedRunsOfEachVariant(directory));
    var settings = new HashMap<>(SETTINGS);
    settings.put(name, "other");
    folders.set(14, savedRun(directory.resolve("other"), EvalVariant.GRAPH, settings, 3));

    // when / then
    assertThatThrownBy(() -> eval.compare(folders, directory.resolve("comparison.md")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "The run in %s does not compare: %s was other, is %s"
                .formatted(directory.resolve("other"), name, SETTINGS.get(name)));
  }

  @Test
  void shouldRefuseRunsOfAnotherModel() {
    // given
    var folders = new ArrayList<>(threeSavedRunsOfEachVariant(directory));
    folders.set(
        14,
        savedRunOf(
            "claude-sonnet-5-5",
            directory.resolve("other"),
            EvalVariant.GRAPH,
            SETTINGS,
            IntStream.range(0, 3)));

    // when / then
    assertThatThrownBy(() -> eval.compare(folders, directory.resolve("comparison.md")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "The run in %s does not compare: model was claude-sonnet-5-5, is claude-opus-5-5"
                .formatted(directory.resolve("other")));
  }

  @Test
  void shouldCompareRunsThatAllLackASharedSetting() {
    // given
    var settings = new HashMap<>(SETTINGS);
    settings.remove("judge");
    var folders = threeSavedRunsOfEachVariant(directory, settings);
    var file = directory.resolve("comparison.md");

    // when
    eval.compare(folders, file);

    // then
    assertThat(file).exists();
  }

  @Test
  void shouldRefuseRunsOfOneVariantWithOtherPrompts() {
    // given
    var folders = new ArrayList<>(threeSavedRunsOfEachVariant(directory));
    var settings = new HashMap<>(SETTINGS);
    settings.put("answers", "v2");
    folders.set(14, savedRun(directory.resolve("v2"), EvalVariant.GRAPH, settings, 3));

    // when / then
    assertThatThrownBy(() -> eval.compare(folders, directory.resolve("comparison.md")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "The run in %s does not compare: answers was v2, is v1"
                .formatted(directory.resolve("v2")));
  }
}
