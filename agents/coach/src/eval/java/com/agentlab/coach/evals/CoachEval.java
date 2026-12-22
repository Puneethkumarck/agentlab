package com.agentlab.coach.evals;

import com.agentlab.coach.test.eval.CoachReport;
import com.agentlab.coach.test.eval.EvalArguments;
import com.agentlab.coach.test.eval.ScenarioEval;

import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

@Slf4j
public final class CoachEval {

  private static final Path EVALS = Path.of("evals");
  private static final Path RUNS = Path.of("build/eval-runs");

  private CoachEval() {}

  public static void main(String[] args) {
    var key = Objects.requireNonNullElse(System.getenv("ANTHROPIC_API_KEY"), "");
    var arguments = EvalArguments.parse(List.of(args), newFolder(), !key.isBlank());
    log.info("The run is saved in {}", arguments.folder());
    new ScenarioEval(EVALS, Path.of("course/course.yaml"))
        .run(arguments)
        .ifPresentOrElse(
            CoachEval::check,
            () -> log.info("Only {} were played: no results written", arguments.only()));
  }

  private static void check(CoachReport report) {
    var problems = report.failedGates();
    log.info("The run cost {} USD; failed gates: {}", report.spent().toPlainString(), problems);
    if (!problems.isEmpty()) {
      throw new IllegalStateException(String.join("; ", problems));
    }
  }

  private static Path newFolder() {
    return RUNS.resolve(Instant.now().truncatedTo(ChronoUnit.SECONDS).toString().replace(":", ""));
  }
}
