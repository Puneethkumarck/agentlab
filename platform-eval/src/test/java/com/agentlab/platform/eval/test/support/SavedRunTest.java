package com.agentlab.platform.eval.test.support;

import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.answer;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.answered;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.datasetOf;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.failed;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.platform.eval.AnswerGraders;
import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.CaseResult.Judgement;
import com.agentlab.platform.eval.EvalReport;
import com.agentlab.platform.eval.JudgeInput;
import com.agentlab.platform.eval.JudgeVerdict;
import com.agentlab.platform.eval.JudgeVerdict.Result;
import com.agentlab.platform.eval.test.support.SavedRun.About;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SavedRunTest {

  private static final LocalDate DAY = LocalDate.parse("2026-12-22");
  private static final About ABOUT =
      new About("opus", "search", Map.of("budget", "60000", "prompt", "v1"), DAY);

  private final CaseResult first =
      new CaseResult(
          answered("one"),
          answer("Yes."),
          List.of(),
          new Judgement(
              new JudgeInput("Yes.", List.of()),
              new JudgeVerdict(Result.PASS, "Said.", "v1", new BigDecimal("0.25"))));
  private final CaseResult second =
      new CaseResult(answered("two"), answer("No."), List.of("an old reason"));

  @TempDir private Path folder;
  private SavedRun saved;

  @BeforeEach
  void startARun() {
    saved = SavedRun.start(folder, ABOUT);
    saved.save(first);
  }

  @Test
  void shouldNameTheCasesItLacks() {
    // when
    var missing = saved.missing(datasetOf(answered("one"), answered("two")));

    // then
    assertThat(missing).containsExactly(answered("two"));
  }

  @Test
  void shouldAddUpWhatItHasCost() {
    // when
    var spent = saved.spent(datasetOf(answered("one"), answered("two")));

    // then
    assertThat(spent).isEqualByComparingTo("0.25");
  }

  @Test
  void shouldStillLackACaseThatEndedInAnError() {
    // given
    saved.save(new CaseResult(answered("two"), failed("0.10"), List.of()));

    // when
    var missing = saved.missing(datasetOf(answered("one"), answered("two")));

    // then
    assertThat(missing).containsExactly(answered("two"));
  }

  @Test
  void shouldNameACaseThatEndedInAnErrorAndNotOneThatWasNeverAsked() {
    // given
    saved.save(new CaseResult(answered("two"), failed("0.10"), List.of()));

    // when
    var ended = saved.endedInError(datasetOf(answered("one"), answered("two")));

    // then
    assertThat(ended).containsExactly(answered("two"));
  }

  @Test
  void shouldCountWhatAFailedAttemptCost() {
    // given
    saved.save(new CaseResult(answered("two"), failed("0.10"), List.of()));
    saved.save(new CaseResult(answered("two"), failed("0.05"), List.of()));
    saved.save(second);

    // when
    var spent = saved.spent(datasetOf(answered("one"), answered("two")));

    // then
    assertThat(spent).isEqualByComparingTo("0.40");
  }

  @Test
  void shouldReadARunSavedBeforeItHadSettings() throws IOException {
    // given
    Files.writeString(
        folder.resolve("run.json"),
        """
        {"model": "opus", "systemPrompt": "v2", "day": "2026-12-20"}
        """);

    // when
    var about = saved.about();

    // then
    assertThat(about).isEqualTo(new About("opus", "v2", LocalDate.parse("2026-12-20")));
  }

  @Test
  void shouldGradeTheSavedAnswersAgain() {
    // given
    saved.save(second);
    var dataset = datasetOf(answered("one"), answered("two"));

    // when
    var report = saved.graded(dataset, List.of(AnswerGraders.OUTCOME));

    // then
    assertThat(report)
        .isEqualTo(
            new EvalReport(
                dataset.agent(),
                "opus",
                "search",
                List.of(first, new CaseResult(answered("two"), answer("No."), List.of()))));
  }

  @Test
  void shouldNotGradeARunThatLacksACase() {
    // when
    var thrown =
        catchThrowable(() -> saved.graded(datasetOf(answered("one"), answered("two")), List.of()));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("lacks the cases [two]");
  }

  @Test
  void shouldNameWhatDiffersFromTheRunNow() {
    // given
    var now = new About("sonnet", "search", Map.of("budget", "90000", "prompt", "v1"), DAY);

    // when
    var differences = saved.differences(now);

    // then
    assertThat(differences)
        .containsExactly("model was opus, is sonnet", "budget was 60000, is 90000");
  }

  @Test
  void shouldGoOnTheNextDay() {
    // given
    var now = new About("opus", "search", ABOUT.settings(), DAY.plusDays(1));

    // when
    var differences = saved.differences(now);

    // then
    assertThat(differences).isEmpty();
    assertThat(saved.about()).isEqualTo(ABOUT);
  }
}
