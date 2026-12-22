package com.agentlab.regulation.test.eval;

import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.SETTINGS;
import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.savedRun;
import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.savedRunOf;
import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.threeSavedRunsOfEachVariant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ComparedRunsTest {

  private static final Path LANTERN = Path.of("src/businessTest/resources/evals-of-the-lantern");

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
            "| one-search | 0/3 (0%) | 0/1 (0%) | 0, 0, 0 |");
  }

  @Test
  void shouldRefuseAVariantWithTwoRuns() {
    // given
    var folders = threeSavedRunsOfEachVariant(directory).subList(1, 9);
    var file = directory.resolve("comparison.md");

    // when / then
    assertThatThrownBy(() -> eval.compare(folders, file))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("The comparison takes 3 runs of each variant, but got 2 of one-search");
    assertThat(Files.exists(file)).isFalse();
  }

  @Test
  void shouldRefuseARunOfAVariantThatIsNotCompared() {
    // given
    var folders = new ArrayList<>(threeSavedRunsOfEachVariant(directory));
    folders.add(savedRun(directory.resolve("other"), EvalVariant.LANGGRAPH, SETTINGS, 3));
    var file = directory.resolve("comparison.md");

    // when / then
    assertThatThrownBy(() -> eval.compare(folders, file))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "The comparison takes no runs of langgraph, only of [one-search, search, graph]");
    assertThat(Files.exists(file)).isFalse();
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
    folders.set(8, savedRun(directory.resolve("broken"), EvalVariant.GRAPH, SETTINGS, 2));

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
    folders.set(8, savedRun(directory.resolve("bell"), EvalVariant.GRAPH, settings, 3));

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
    folders.set(8, savedRun(directory.resolve("other"), EvalVariant.GRAPH, settings, 3));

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
        8,
        savedRunOf(
            "claude-sonnet-5-5", directory.resolve("other"), EvalVariant.GRAPH, SETTINGS, 3));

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
    folders.set(8, savedRun(directory.resolve("v2"), EvalVariant.GRAPH, settings, 3));

    // when / then
    assertThatThrownBy(() -> eval.compare(folders, directory.resolve("comparison.md")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "The run in %s does not compare: answers was v2, is v1"
                .formatted(directory.resolve("v2")));
  }
}
