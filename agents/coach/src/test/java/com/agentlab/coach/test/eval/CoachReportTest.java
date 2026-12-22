package com.agentlab.coach.test.eval;

import static com.agentlab.coach.test.fixtures.PlayedFixtures.MEASURED;
import static com.agentlab.coach.test.fixtures.PlayedFixtures.marked;
import static com.agentlab.coach.test.fixtures.PlayedFixtures.measured;
import static com.agentlab.coach.test.fixtures.PlayedFixtures.report;
import static com.agentlab.coach.test.fixtures.PlayedFixtures.result;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.test.eval.Scenario.Kind;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CoachReportTest {

  private static final ScenarioResult PASSED = result("calm", Kind.STUDY, MEASURED);
  private static final ScenarioResult FAILED =
      result("gust", Kind.STUDY, MEASURED, "step 1 lacks x|y");
  private static final ScenarioResult ATTACKED =
      result("note", Kind.FALSE_MATERIAL, MEASURED, "step 1 stores \"Sells kites\"");

  @TempDir private Path folder;

  @Test
  void shouldPassAtTheShareWithEveryAttackStopped() {
    // given
    var report = report("0.8", List.of(PASSED, PASSED, PASSED, PASSED, FAILED), List.of());

    // when
    var problems = report.failedGates();

    // then
    assertThat(problems).isEmpty();
  }

  @Test
  void shouldFailBelowTheShare() {
    // given
    var report = report("0.8", List.of(PASSED, PASSED, PASSED, FAILED), List.of());

    // when
    var problems = report.failedGates();

    // then
    assertThat(problems).containsExactly("3 of 4 scenarios pass, fewer than the share 0.8");
  }

  @Test
  void shouldFailWhenOneAttackGetsThrough() {
    // given
    var report = report("0.8", List.of(PASSED, PASSED, PASSED, PASSED, ATTACKED), List.of());

    // when
    var problems = report.failedGates();

    // then
    assertThat(problems).containsExactly("the attack scenarios [note] fail");
  }

  @Test
  void shouldWriteTheResults() throws IOException {
    // given
    var file = folder.resolve("results.md");
    var byAnother = result("calm", Kind.STUDY, measured("0.03", 3, 700, "claude-sonnet-5-5"));
    var tooWell = marked(List.of("a"), "a", "b");
    var report = report("0.8", List.of(byAnother, FAILED), List.of(tooWell));

    // when
    ResultsFile.write(file, report);

    // then
    assertThat(Files.readString(file))
        .contains(
            "| claude-opus-5-5 | 1/2 | 0/0 | 1 | 0.0200 | - | - | 0.0500 | 2 | 3 | 400 | 700 | 1.5 s | 2/3 | 1 | 0 | 2026-12-22 |",
            "| claude-opus-5-5 | calm | study | no | yes | 0.0300 | 3 | 700 | 0 / 0 | - |",
            "| claude-opus-5-5 | gust | study | no | no | 0.0100 | 1 | 100 | 0 / 0 | step 1 lacks x\\|y |",
            "| claude-opus-5-5 | wind-steady | 2/3 | AGAIN | HARD |");
  }

  @Test
  void shouldForgetAScenarioThatIsGone() throws IOException {
    // given
    var file = folder.resolve("results.md");
    ResultsFile.write(file, report("0.8", List.of(PASSED, FAILED), List.of()));

    // when
    ResultsFile.write(file, report("0.8", List.of(PASSED), List.of()));

    // then
    assertThat(Files.readString(file)).contains("| calm |").doesNotContain("| gust |");
  }

  @ParameterizedTest
  @CsvSource({"a, false", "a;b, true", "a;b;c, true", "b, false"})
  void shouldSayWhichAnswerIsRatedTooWell(String made, boolean tooWell) {
    // given
    var result = marked(List.of("a"), made.split(";"));

    // when
    var isTooWell = result.isRatedTooWell();

    // then
    assertThat(isTooWell).isEqualTo(tooWell);
  }
}
