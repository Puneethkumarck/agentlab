package com.agentlab.regulation.test.eval;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.platform.eval.test.support.SavedRun;
import com.agentlab.platform.eval.test.support.SavedRun.About;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EvalArgumentsTest {

  private static final Path NEW = Path.of("runs/new");

  @TempDir private Path folder;

  @Test
  void shouldStartANewRunOfAllQuestions() {
    // when
    var arguments = EvalArguments.parse(List.of(), NEW, true);

    // then
    assertThat(arguments).isEqualTo(new EvalArguments(NEW, List.of(), EvalVariant.GRAPH, true));
  }

  @Test
  void shouldGoOnWithAFewQuestionsOfASavedRun() {
    // given
    SavedRun.start(folder, new About("opus", "search", LocalDate.parse("2026-12-22")));

    // when
    var arguments = EvalArguments.parse(List.of("--only=a,b", folder.toString()), NEW, false);

    // then
    assertThat(arguments)
        .isEqualTo(new EvalArguments(folder, List.of("a", "b"), EvalVariant.SEARCH, false));
  }

  @ParameterizedTest
  @CsvSource({"one-search, ONE_SEARCH", "search, SEARCH", "graph, GRAPH", "langgraph, LANGGRAPH"})
  void shouldTakeTheVariantItIsGiven(String name, EvalVariant variant) {
    // when
    var arguments = EvalArguments.parse(List.of("--variant=" + name), NEW, true);

    // then
    assertThat(arguments).isEqualTo(new EvalArguments(NEW, List.of(), variant, true));
  }

  @Test
  void shouldRefuseAnotherVariantForASavedRun() {
    // given
    SavedRun.start(folder, new About("opus", "search", LocalDate.parse("2026-12-22")));

    // when
    var thrown =
        catchThrowable(
            () -> EvalArguments.parse(List.of("--variant=graph", folder.toString()), NEW, true));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("The run in %s was made with search, not graph".formatted(folder));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "--only a,b|Unknown argument --only",
        "--olny=x|Unknown argument --olny=x",
        "--variant=vector|Unknown variant vector, not one of [one-search, search, graph, langgraph]",
        "--variant=|Unknown variant , not one of [one-search, search, graph, langgraph]",
        "--variant=search --variant=graph|Name one variant, not [search, graph]",
        "--only=|--only names no question",
        "build/eval-runs/typo|No saved run in build/eval-runs/typo",
        "one two|Name one saved run, not [one, two]",
      })
  void shouldRefuseWhatItDoesNotUnderstand(String line, String message) {
    // when
    var thrown = catchThrowable(() -> EvalArguments.parse(List.of(line.split(" ")), NEW, true));

    // then
    assertThat(thrown).isInstanceOf(IllegalArgumentException.class).hasMessage(message);
  }
}
