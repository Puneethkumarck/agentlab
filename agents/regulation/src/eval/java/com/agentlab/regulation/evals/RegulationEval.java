package com.agentlab.regulation.evals;

import com.agentlab.platform.eval.EvalDatasets;
import com.agentlab.platform.eval.EvalReport;
import com.agentlab.platform.eval.PassRateGate;
import com.agentlab.regulation.test.eval.AnswerEval;
import com.agentlab.regulation.test.eval.EvalArguments;
import com.agentlab.regulation.test.eval.ResumeCheck;

import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

@Slf4j
public final class RegulationEval {

  private static final Path EVALS = Path.of("evals");
  private static final Path CORPUS = Path.of("corpus");
  private static final Path RUNS = Path.of("build/eval-runs");

  private RegulationEval() {}

  public static void main(String[] args) {
    var key = Objects.requireNonNullElse(System.getenv("ANTHROPIC_API_KEY"), "");
    var stopAndResume = ResumeCheck.wanted(List.of(args), !key.isBlank());
    if (stopAndResume.isPresent()) {
      var question = stopAndResume.get();
      log.info(
          "Stopped and resumed {}: {}", question, new ResumeCheck(EVALS, CORPUS).run(question));
      return;
    }
    var arguments = EvalArguments.parse(List.of(args), newFolder(), !key.isBlank());
    log.info("The run is saved in {}", arguments.folder());
    new AnswerEval(EVALS, CORPUS)
        .run(arguments)
        .ifPresentOrElse(
            RegulationEval::check,
            () -> log.info("Only {} were asked: no results written", arguments.only()));
  }

  private static void check(EvalReport report) {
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
