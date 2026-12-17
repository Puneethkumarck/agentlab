package com.agentlab.platform.eval;

import java.util.List;

public record CaseResult(EvalCase evalCase, CaseRun run, List<String> failures) {

  public CaseResult {
    failures = List.copyOf(failures);
  }

  public boolean passed() {
    return failures.isEmpty();
  }
}
