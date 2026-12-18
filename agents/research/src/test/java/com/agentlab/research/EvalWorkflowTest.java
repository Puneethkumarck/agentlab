package com.agentlab.research;

import static org.assertj.core.api.Assertions.assertThat;

import tools.jackson.databind.JsonNode;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

class EvalWorkflowTest {

  private static final Path WORKFLOW = Path.of("../../.github/workflows/eval.yml");
  private static final JsonNode EVAL = new YAMLMapper().readTree(WORKFLOW.toFile());
  private static final JsonNode JOB = EVAL.get("jobs").get("smoke");
  private static final String KEY = "${{ secrets.ANTHROPIC_API_KEY }}";
  private static final String EVAL_TASK = "./gradlew :agents:research:eval";

  @Test
  void shouldRunOnPullRequestsToMainAndNeverOnPullRequestTarget() {
    // when
    var triggers = EVAL.get("on");

    // then
    assertThat(triggers.propertyNames()).containsExactly("pull_request");
    assertThat(triggers.get("pull_request").get("branches").get(0).asString()).isEqualTo("main");
  }

  @Test
  void shouldRunOnlyOnOwnersPullRequestsFromThisRepository() {
    // when
    var condition = JOB.get("if").asString();

    // then
    assertThat(condition)
        .isEqualTo(
            "github.event.pull_request.user.login == github.repository_owner"
                + " && github.triggering_actor == github.repository_owner"
                + " && github.event.pull_request.head.repo.full_name == github.repository");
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
  void shouldNameTheSecretOnlyInThoseThreeStepsOfTheOnlyJob() throws IOException {
    // when
    var text = Files.readString(WORKFLOW);

    // then
    assertThat(EVAL.get("jobs").propertyNames()).containsExactly("smoke");
    assertThat(Pattern.compile("secrets").matcher(text).results().count()).isEqualTo(3);
    assertThat(Pattern.compile(Pattern.quote(KEY)).matcher(text).results().count()).isEqualTo(3);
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
    var framework = step("Framework loop on Claude (gated)");
    var handWritten = step("Hand-written loop on Claude (reported)");

    // then
    assertThat(framework.get("run").asString()).isEqualTo(EVAL_TASK);
    assertThat(framework.has("if")).isFalse();
    assertThat(framework.has("continue-on-error")).isFalse();
    assertThat(handWritten.get("run").asString()).isEqualTo(EVAL_TASK);
    assertThat(env(handWritten, "RESEARCH_LOOP")).isEqualTo("hand-written");
    assertThat(handWritten.get("if").asString()).isEqualTo("${{ !cancelled() }}");
    assertThat(handWritten.get("continue-on-error").asBoolean()).isTrue();
    assertThat(index(framework)).isLessThan(index(handWritten));
  }

  @Test
  void shouldWriteOnlyThisJobsResultRowsToTheJobSummary() {
    // when
    var summary = steps().getLast();

    // then
    assertThat(summary.get("if").asString()).isEqualTo("${{ !cancelled() }}");
    assertThat(summary.get("run").asString())
        .contains("git diff -U0 --no-color -- agents/research/evals/results.md")
        .contains("grep '^+| '")
        .contains(">> \"$GITHUB_STEP_SUMMARY\"");
  }

  @Test
  void shouldTimeOutAndCancelSupersededRuns() {
    // when
    var timeout = JOB.get("timeout-minutes").asInt();
    var concurrency = EVAL.get("concurrency");

    // then
    assertThat(timeout).isEqualTo(20);
    assertThat(concurrency.get("group").asString())
        .isEqualTo("eval-${{ github.event.pull_request.number }}");
    assertThat(concurrency.get("cancel-in-progress").asBoolean()).isTrue();
  }

  private static List<JsonNode> steps() {
    return JOB.get("steps").values().stream().toList();
  }

  private static JsonNode step(String name) {
    return steps().stream()
        .filter(step -> step.has("name") && name.equals(step.get("name").asString()))
        .findFirst()
        .orElseThrow();
  }

  private static int index(JsonNode step) {
    var steps = steps();
    return IntStream.range(0, steps.size())
        .filter(i -> steps.get(i) == step)
        .findFirst()
        .orElseThrow();
  }

  private static String env(JsonNode step, String name) {
    var env = step.get("env");
    return env == null || !env.has(name) ? null : env.get(name).asString();
  }
}
