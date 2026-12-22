package com.agentlab.regulation.evals;

import com.agentlab.regulation.test.eval.AnswerEval;

import java.nio.file.Path;
import java.util.Arrays;

public final class CompareVariants {

  private static final Path EVALS = Path.of("evals");

  private CompareVariants() {}

  public static void main(String[] args) {
    new AnswerEval(EVALS, Path.of("corpus"))
        .compare(Arrays.stream(args).map(Path::of).toList(), EVALS.resolve("comparison.md"));
  }
}
