package com.agentlab.regulation.evals;

import com.agentlab.platform.eval.EvalDatasets;
import com.agentlab.platform.eval.PassRateGate;
import com.agentlab.regulation.test.eval.AnswerEval;

import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;

@Slf4j
public final class RegulationEval {

  private static final Path EVALS = Path.of("evals");
  private static final Path RUNS = Path.of("build/eval-runs");
  private static final String ONLY = "--only=";

  private RegulationEval() {}

  public static void main(String[] args) {
    var only =
        Arrays.stream(args)
            .filter(argument -> argument.startsWith(ONLY))
            .flatMap(argument -> Arrays.stream(argument.substring(ONLY.length()).split(",")))
            .toList();
    var folder =
        Arrays.stream(args)
            .filter(argument -> !argument.startsWith("--"))
            .findFirst()
            .map(Path::of)
            .orElseGet(RegulationEval::newFolder);
    var eval = new AnswerEval(EVALS, Path.of("corpus"));
    log.info("The run is saved in {}", folder);
    var saved = eval.ask(folder, only);
    if (!only.isEmpty()) {
      log.info("Only {} were asked: no results written", List.copyOf(only));
      return;
    }
    var report = eval.grade(saved);
    var verdict = PassRateGate.check(EvalDatasets.load(EVALS.resolve("questions.yaml")), report);
    log.info("{}", verdict.message());
    if (!verdict.passed()) {
      throw new IllegalStateException(verdict.message());
    }
  }

  private static Path newFolder() {
    var now = Instant.now().truncatedTo(ChronoUnit.SECONDS).toString().replace(":", "");
    return RUNS.resolve(now);
  }
}
