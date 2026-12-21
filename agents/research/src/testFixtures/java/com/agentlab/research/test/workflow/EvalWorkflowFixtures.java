package com.agentlab.research.test.workflow;

import static java.nio.charset.StandardCharsets.UTF_8;
import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class EvalWorkflowFixtures {

  public static final Path WORKFLOW = Path.of("../../.github/workflows/eval.yml");
  public static final Path SLACK_SCRIPT = Path.of("../../.github/scripts/eval_slack.py");
  public static final Path SCORES_SCRIPT = Path.of("../../.github/scripts/eval_scores.py");
  public static final JsonNode EVAL = new YAMLMapper().readTree(WORKFLOW.toFile());
  public static final JsonNode JOB = EVAL.get("jobs").get("smoke");
  public static final JsonNode SCORES_JOB = EVAL.get("jobs").get("scores");
  public static final String KEY = "${{ secrets.ANTHROPIC_API_KEY }}";
  public static final String WEBHOOK = "${{ secrets.SLACK_EVALS_WEBHOOK }}";
  public static final String EVAL_TASK = "./gradlew :agents:research:eval";

  public static List<JsonNode> steps() {
    return JOB.get("steps").values().stream().toList();
  }

  public static JsonNode step(String name) {
    return steps().stream()
        .filter(step -> step.has("name") && name.equals(step.get("name").asString()))
        .findFirst()
        .orElseThrow();
  }

  public static int index(JsonNode step) {
    var steps = steps();
    return IntStream.range(0, steps.size())
        .filter(i -> steps.get(i) == step)
        .findFirst()
        .orElseThrow();
  }

  public static String bash(Path dir, String script, Map<String, String> environment)
      throws IOException, InterruptedException {
    var builder =
        new ProcessBuilder("bash", "-e", "-c", script)
            .directory(dir.toFile())
            .redirectErrorStream(true);
    builder.environment().putAll(environment);
    var process = builder.start();
    var output = new String(process.getInputStream().readAllBytes(), UTF_8);
    if (process.waitFor() != 0) {
      throw new IllegalStateException("The step failed: " + output);
    }
    return output;
  }

  public static @Nullable String env(JsonNode step, String name) {
    var env = step.get("env");
    return env == null || !env.has(name) ? null : env.get(name).asString();
  }
}
