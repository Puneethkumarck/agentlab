package com.agentlab.platform.eval;

import java.util.Optional;

public interface Grader {

  Optional<String> failure(EvalCase evalCase, CaseRun run);
}
