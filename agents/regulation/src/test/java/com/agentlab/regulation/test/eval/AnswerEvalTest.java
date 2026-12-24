package com.agentlab.regulation.test.eval;

import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.SETTINGS;
import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.savedRun;
import static com.agentlab.regulation.test.fixtures.ComparisonFixtures.savedRunOfTheHarder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AnswerEvalTest {

  private static final Path LANTERN = Path.of("src/test/resources/evals-to-compare");

  @TempDir private Path directory;
  private final AnswerEval eval = new AnswerEval(LANTERN, Path.of("src/testFixtures/corpus"));

  @Test
  void shouldNotAskTheHarderQuestionsInACompleteRunOfTheFirst() {
    // given
    var folder = savedRun(directory.resolve("first"), EvalVariant.GRAPH, SETTINGS, 3);
    var arguments = new EvalArguments(folder, List.of(), EvalVariant.GRAPH, false);

    // when
    var thrown = catchThrowable(() -> eval.run(arguments));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "The run in %s is a complete run of the first questions; ask the harder and Japan"
                    .formatted(folder)
                + " questions in runs of their own, with --only");
  }

  @Test
  void shouldNotAskJapansQuestionsInARunOfAllTheOthers() {
    // given
    var folder = savedRun(directory.resolve("before-japan"), EvalVariant.GRAPH, SETTINGS, 4);
    var arguments = new EvalArguments(folder, List.of(), EvalVariant.GRAPH, false);

    // when
    var thrown = catchThrowable(() -> eval.run(arguments));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "The run in %s is a complete run of the first and harder questions; ask the Japan"
                    .formatted(folder)
                + " questions in runs of their own, with --only");
  }

  @Test
  void shouldNotAskANamedFirstQuestionInACompleteRunOfTheHarder() {
    // given
    var folder = savedRunOfTheHarder(directory.resolve("harder"), EvalVariant.GRAPH, SETTINGS);
    var arguments = new EvalArguments(folder, List.of("record"), EvalVariant.GRAPH, false);

    // when
    var thrown = catchThrowable(() -> eval.run(arguments));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "The run in %s is a complete run of the harder questions; ask the first and Japan"
                    .formatted(folder)
                + " questions in runs of their own, with --only");
  }
}
