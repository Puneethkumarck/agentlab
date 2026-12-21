package com.agentlab.repodesk.test.eval;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.eval.EvalDatasets;
import com.agentlab.repodesk.test.frozen.FrozenCopy;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class CommittedKeyTest {

  private static final Path EVALS = Path.of("evals");
  private static final EvalDataset DATASET = EvalDatasets.load(EVALS.resolve("questions.yaml"));
  private static final AnswerKey KEY = AnswerKey.load(EVALS.resolve("answer-key.yaml"));
  private static final CopyFacts COPY = new CopyFacts(FrozenCopy.load(EVALS), EVALS);

  static Stream<String> cases() {
    return KEY.answers().keySet().stream().sorted();
  }

  @Test
  void shouldFitTheDataset() {
    // when
    var problems = KEY.problemsWith(DATASET);

    // then
    assertThat(problems).isEmpty();
    assertThat(DATASET.costCapUsd()).isLessThanOrEqualTo(new BigDecimal("5"));
  }

  @ParameterizedTest
  @MethodSource("cases")
  void shouldNameOnlySourcesOfTheCopy(String id) {
    // when
    var missing = KEY.answers().get(id).sources().stream().filter(name -> !COPY.holds(name));

    // then
    assertThat(missing).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"4", "5", "9", "15", "18"})
  void shouldForbidAYesWhereTheAnswerIsNo(String id) {
    // when
    var forbidden = KEY.answers().get(id).forbidden();

    // then
    assertThat(forbidden)
        .anyMatch(pattern -> pattern.isIn("Yes, it does, not only at night."))
        .noneMatch(pattern -> pattern.isIn("No. Yes would be wrong."));
  }

  @ParameterizedTest
  @ValueSource(ints = {97, 98, 99, 100, 101, 102, 103, 104, 105, 106})
  void shouldRestOnIssuesThatAreStillOpen(int issue) {
    // when
    var open = COPY.isOpen(issue);

    // then
    assertThat(open).isTrue();
  }

  @Test
  void shouldRestOnTheBaselineBeingBuilt() {
    // when
    var open = COPY.isOpen(93);

    // then
    assertThat(open).isFalse();
  }

  @Test
  void shouldNameExactlyTheIssuesThatWaitOnAPerson() {
    // when
    var waiting = COPY.openIssuesLabelled("ready-for-human");

    // then
    assertThat(KEY.answers().get("12").sources()).containsExactlyInAnyOrderElementsOf(waiting);
    assertThat(KEY.answers().get("12").items())
        .hasSameSizeAs(waiting)
        .allMatch(item -> waiting.stream().anyMatch(item::isIn));
  }

  @Test
  void shouldNameExactlyWhatWasMergedOnTheDayOfTheCopy() {
    // when
    var merged = COPY.mergedOnTheDay();

    // then
    assertThat(KEY.answers().get("17").sources()).containsExactlyInAnyOrderElementsOf(merged);
    assertThat(KEY.answers().get("17").facts())
        .allMatch(fact -> fact.isIn("There were %d.".formatted(merged.size())));
  }

  @Test
  void shouldNameTheLatestRunOfMainAndTheLastThatPassed() {
    // when
    var state = COPY.checksOfMain();

    // then
    assertThat(KEY.answers().get("16").sources()).contains("CI run " + state.latest());
    assertThat(KEY.answers().get("16").items())
        .allMatch(item -> item.isIn(String.valueOf(state.lastPassed())));
    assertThat(KEY.answers().get("16").facts().getFirst())
        .matches(fact -> fact.isIn("The last %d failed.".formatted(state.failedSince())));
  }
}
