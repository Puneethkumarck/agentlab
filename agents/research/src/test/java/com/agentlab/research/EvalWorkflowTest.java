package com.agentlab.research;

import static com.agentlab.research.test.workflow.EvalWorkflowFixtures.EVAL;
import static com.agentlab.research.test.workflow.EvalWorkflowFixtures.EVAL_TASK;
import static com.agentlab.research.test.workflow.EvalWorkflowFixtures.JOB;
import static com.agentlab.research.test.workflow.EvalWorkflowFixtures.KEY;
import static com.agentlab.research.test.workflow.EvalWorkflowFixtures.SCORES_JOB;
import static com.agentlab.research.test.workflow.EvalWorkflowFixtures.SCORES_SCRIPT;
import static com.agentlab.research.test.workflow.EvalWorkflowFixtures.SLACK_SCRIPT;
import static com.agentlab.research.test.workflow.EvalWorkflowFixtures.WEBHOOK;
import static com.agentlab.research.test.workflow.EvalWorkflowFixtures.WORKFLOW;
import static com.agentlab.research.test.workflow.EvalWorkflowFixtures.bash;
import static com.agentlab.research.test.workflow.EvalWorkflowFixtures.env;
import static com.agentlab.research.test.workflow.EvalWorkflowFixtures.index;
import static com.agentlab.research.test.workflow.EvalWorkflowFixtures.step;
import static com.agentlab.research.test.workflow.EvalWorkflowFixtures.steps;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.eval.ResultsTable;
import com.agentlab.platform.eval.test.support.FailedCasesFile;
import com.agentlab.research.application.config.ResearchProperties;

import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EvalWorkflowTest {

  private static final Path ROOT = Path.of("../..");
  private static final Path EVAL_PROGRAM =
      Path.of("src/eval/java/com/agentlab/research/evals/ResearchEval.java");

  private static final String PRINT_SCORES = SCORES_JOB.get("steps").get(0).get("run").asString();

  @Test
  void shouldRunNightlyAndOnAManualRunButNeverOnAPullRequest() {
    // when
    var triggers = EVAL.get("on");

    // then
    assertThat(triggers.propertyNames()).containsExactly("schedule", "workflow_dispatch");
    assertThat(triggers.get("workflow_dispatch").isEmpty()).isTrue();
    assertThat(
            triggers.get("schedule").values().stream().map(entry -> entry.get("cron").asString()))
        .containsExactly("17 3 * * *");
  }

  @Test
  void shouldRunOnlyOnMainOfThisRepository() {
    // when
    var condition = JOB.get("if").asString();

    // then
    assertThat(condition)
        .isEqualTo(
            "github.repository == 'Puneethkumarck/agentlab' && github.ref == 'refs/heads/main'");
  }

  @Test
  void shouldGiveTheKeyOnlyToTheKeyCheckAndTheEvalSteps() {
    // when
    var stepsWithKey =
        steps().stream().filter(step -> KEY.equals(env(step, "ANTHROPIC_API_KEY"))).toList();

    // then
    assertThat(stepsWithKey)
        .extracting(step -> step.get("name").asString())
        .containsExactly(
            "API key is set",
            "Framework loop on Claude (gated)",
            "Hand-written loop on Claude (reported)");
    assertThat(JOB.has("env")).isFalse();
    assertThat(EVAL.has("env")).isFalse();
  }

  @Test
  void shouldNameNoSecretsButTheKeyInThoseThreeStepsAndTheWebhookInTheEvalJob() throws IOException {
    // when
    var text = Files.readString(WORKFLOW);

    // then
    assertThat(EVAL.get("jobs").propertyNames()).containsExactly("smoke", "scores");
    assertThat(Pattern.compile("secrets").matcher(text).results().count()).isEqualTo(4);
    assertThat(Pattern.compile(Pattern.quote(KEY)).matcher(text).results().count()).isEqualTo(3);
    assertThat(Pattern.compile(Pattern.quote(WEBHOOK)).matcher(text).results().count())
        .isEqualTo(1);
  }

  @Test
  void shouldPinEveryActionToACommit() {
    // when
    var uses =
        steps().stream().filter(step -> step.has("uses")).map(step -> step.get("uses").asString());

    // then
    assertThat(uses).isNotEmpty().allMatch(use -> use.matches("[\\w.-]+(/[\\w.-]+)+@[0-9a-f]{40}"));
  }

  @Test
  void shouldFailFirstWhenTheKeyIsEmpty() {
    // when
    var first = steps().getFirst();

    // then
    assertThat(first.get("name").asString()).isEqualTo("API key is set");
    assertThat(first.get("run").asString())
        .startsWith("test -n \"$(printf '%s' \"${ANTHROPIC_API_KEY}\" | tr -d '[:space:]')\"");
  }

  @Test
  void shouldLetOnlyTheFrameworkLoopDecideTheJob() {
    // when
    var loops =
        List.of(
            step("Framework loop on Claude (gated)"),
            step("Hand-written loop on Claude (reported)"));

    // then
    assertThat(loops.getFirst().get("run").asString()).isEqualTo(EVAL_TASK);
    assertThat(loops.getFirst().has("if")).isFalse();
    assertThat(loops.getFirst().has("continue-on-error")).isFalse();
    assertThat(loops.getLast().get("run").asString()).isEqualTo(EVAL_TASK);
    assertThat(env(loops.getLast(), "RESEARCH_LOOP")).isEqualTo("hand-written");
    assertThat(loops.getLast().get("if").asString())
        .isEqualTo("${{ !cancelled() && steps.key.outcome == 'success' }}");
    assertThat(step("API key is set").get("id").asString()).isEqualTo("key");
    assertThat(loops.getLast().get("continue-on-error").asBoolean()).isTrue();
    assertThat(index(loops.getFirst())).isLessThan(index(loops.getLast()));
  }

  @Test
  void shouldHeadTheJobSummaryWithTheResultsTablesHeader() {
    // when
    var summary = step("Results").get("run").asString();

    // then
    assertThat(summary).contains("'" + ResultsTable.HEADER + "'");
    assertThat(summary).contains("'" + ResultsTable.HEADER.replaceAll("[^|]+", "---") + "'");
  }

  @Test
  void shouldWriteOnlyThisJobsResultRowsToTheJobSummary() {
    // when
    var summary = step("Results");

    // then
    assertThat(summary.get("if").asString()).isEqualTo("${{ !cancelled() }}");
    assertThat(summary.get("run").asString())
        .contains("git diff -U0 --no-color -- agents/research/evals/results.md")
        .contains("grep '^+| '")
        .contains(">> \"$GITHUB_STEP_SUMMARY\"");
  }

  @Test
  void shouldPostThisJobsRowsToSlackLastWhateverHappenedBefore() throws IOException {
    // when
    var slack = steps().getLast();

    // then
    assertThat(slack)
        .isEqualTo(
            new YAMLMapper()
                .readTree(
                    """
                    name: Results to Slack
                    if: ${{ always() }}
                    continue-on-error: true
                    env:
                      SLACK_EVALS_WEBHOOK: ${{ secrets.SLACK_EVALS_WEBHOOK }}
                      GATED_OUTCOME: ${{ steps.gated.outcome }}
                      RUN_URL: ${{ github.server_url }}/${{ github.repository }}/actions/runs/${{ github.run_id }}
                    run: git diff -U0 --no-color -- agents/research/evals/results.md | python3 .github/scripts/eval_slack.py
                    """));
    assertThat(step("Framework loop on Claude (gated)").get("id").asString()).isEqualTo("gated");
    assertThat(Files.readString(SLACK_SCRIPT))
        .contains(
            "HEADER = \"" + ResultsTable.HEADER + "\"",
            "GATED = \"framework\"",
            "LOOPS = (GATED, \"hand-written\")");
    assertThat(ResearchProperties.Loop.values())
        .containsExactly(ResearchProperties.Loop.FRAMEWORK, ResearchProperties.Loop.HAND_WRITTEN);
  }

  @Test
  void shouldGiveTheScoresToTheNextJobWhateverHappenedBefore() throws IOException {
    // when
    var scores = step("Scores");

    // then
    assertThat(scores)
        .isEqualTo(
            new YAMLMapper()
                .readTree(
                    """
                    name: Scores
                    id: scores
                    if: ${{ always() }}
                    continue-on-error: true
                    env:
                      GATED_OUTCOME: ${{ steps.gated.outcome }}
                      COMMIT: ${{ github.sha }}
                    run: |
                      text=$(git diff -U0 --no-color -- agents/research/evals/results.md | python3 -B .github/scripts/eval_scores.py agents/research/build/eval-transcripts)
                      printf 'text<<END_OF_SCORES\\n%s\\nEND_OF_SCORES\\n' "$text" >> "$GITHUB_OUTPUT"
                    """));
    assertThat(JOB.get("outputs").get("scores").asString())
        .isEqualTo("${{ steps.scores.outputs.text }}");
    assertThat(index(scores)).isGreaterThan(index(step("Hand-written loop on Claude (reported)")));
    assertThat(Files.readString(SCORES_SCRIPT)).contains('"' + FailedCasesFile.NAME + '"');
  }

  @Test
  void shouldWriteTheScoresAsOneMultilineOutput(@TempDir Path dir)
      throws IOException, InterruptedException {
    // given
    var output = dir.resolve("output");

    // when
    bash(
        ROOT,
        step("Scores").get("run").asString(),
        Map.of(
            "GITHUB_OUTPUT", output.toString(), "GATED_OUTCOME", "skipped", "COMMIT", "e748b30"));

    // then
    assertThat(Files.readString(output))
        .matches(
            "(?s)text<<END_OF_SCORES\nEval on main, [^\n]+commit e748b30: .+\nEND_OF_SCORES\n");
  }

  @Test
  void shouldWriteNoOutputWhenTheScoresScriptFails(@TempDir Path dir) {
    // given
    var output = dir.resolve("output");
    var environment = Map.of("GITHUB_OUTPUT", output.toString());

    // when/then
    assertThatThrownBy(() -> bash(dir, step("Scores").get("run").asString(), environment))
        .isInstanceOf(IllegalStateException.class);
    assertThat(output).doesNotExist();
  }

  @Test
  void shouldWriteTheFailedCasesWhereTheScoresStepReadsThem() throws IOException {
    // when
    var eval = Files.readString(EVAL_PROGRAM);

    // then
    assertThat(eval)
        .containsSubsequence(
            "TRANSCRIPTS = Path.of(\"build/eval-transcripts\")",
            "TRANSCRIPTS.resolve(loop)",
            "FailedCasesFile.clear(transcripts)",
            "FailedCasesFile.write(transcripts, report)",
            "ResultsTable.write(RESULTS, report");
  }

  @Test
  void shouldPrintTheScoresInAJobOfTheirOwnThatHoldsNothingElse() {
    // when
    var job = SCORES_JOB;

    // then
    assertThat(job.get("name").asString()).isEqualTo("eval scores");
    assertThat(job.get("needs").asString()).isEqualTo("smoke");
    assertThat(job.get("if").asString()).isEqualTo("always() && " + JOB.get("if").asString());
    assertThat(job.get("permissions").isEmpty()).isTrue();
    assertThat(job.get("steps")).hasSize(1);
    assertThat(job.get("steps").get(0).has("uses")).isFalse();
    assertThat(env(job.get("steps").get(0), "SCORES"))
        .isEqualTo("${{ needs.smoke.outputs.scores }}");
    assertThat(env(job.get("steps").get(0), "RESULT")).isEqualTo("${{ needs.smoke.result }}");
    assertThat(env(job.get("steps").get(0), "COMMIT")).isEqualTo("${{ github.sha }}");
  }

  @Test
  void shouldPrintTheScoresAsTheyAre() throws IOException, InterruptedException {
    // given
    var scores = "Eval on main: passed\nframework: 100.0%, $0.0189 $(date) `date`";

    // when
    var printed =
        bash(
            ROOT, PRINT_SCORES, Map.of("SCORES", scores, "RESULT", "failure", "COMMIT", "e748b30"));

    // then
    assertThat(printed).isEqualTo(scores + "\n");
  }

  @Test
  void shouldSayThatTheEvalDidNotFinishWhenItGaveNoScores()
      throws IOException, InterruptedException {
    // when
    var printed =
        bash(ROOT, PRINT_SCORES, Map.of("SCORES", "", "RESULT", "cancelled", "COMMIT", "e748b30"));

    // then
    assertThat(printed)
        .matches(
            "Eval on main, \\d{4}-\\d\\d-\\d\\d, commit e748b30: no scores, the eval did not finish"
                + " or its scores were lost \\(its job's result: cancelled\\)\n");
  }

  @Test
  void shouldClearTheCommittedRowsBeforeTheLoopsSoThatAnEqualRowCountsAsNew() {
    // when
    var clear = step("Clear the committed rows");

    // then
    assertThat(clear.get("run").asString())
        .isEqualTo(
            "sed -i '/^| [a-z]/d' agents/research/evals/results.md"
                + " && git add agents/research/evals/results.md");
    assertThat(index(clear)).isLessThan(index(step("Framework loop on Claude (gated)")));
  }

  @Test
  void shouldTimeOutAndQueueRatherThanCancelARunningEval() {
    // when
    var concurrency = JOB.get("concurrency");

    // then
    assertThat(JOB.get("timeout-minutes").asInt()).isEqualTo(20);
    assertThat(concurrency.get("group").asString()).isEqualTo("eval");
    assertThat(concurrency.get("cancel-in-progress").asBoolean()).isFalse();
    assertThat(EVAL.has("concurrency")).isFalse();
  }

  @Test
  void shouldRunMainsOwnCodeOnAHostedRunnerWithReadOnlyAccess() {
    // when
    var checkout =
        steps().stream()
            .filter(step ->
                step.has("uses") && step.get("uses").asString().startsWith("actions/checkout@"))
            .findFirst()
            .orElseThrow();

    // then
    assertThat(checkout.has("with")).isFalse();
    assertThat(checkout.get("if").asString()).isEqualTo("${{ always() }}");
    assertThat(EVAL.get("permissions").propertyNames()).containsExactly("contents");
    assertThat(EVAL.get("permissions").get("contents").asString()).isEqualTo("read");
    assertThat(JOB.has("permissions")).isFalse();
    assertThat(JOB.get("runs-on").asString()).isEqualTo("ubuntu-latest");
    assertThat(JOB.has("continue-on-error")).isFalse();
  }
}
