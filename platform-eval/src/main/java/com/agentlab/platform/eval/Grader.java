package com.agentlab.platform.eval;

import java.util.Map;
import java.util.Optional;

public interface Grader {

  Optional<String> failure(EvalCase evalCase, CaseRun run);

  default Map<String, Double> metrics(EvalCase evalCase, CaseRun run) {
    return Map.of();
  }
}
