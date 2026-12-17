package com.agentlab.platform.eval;

@FunctionalInterface
public interface EvalTarget {

  CaseRun run(EvalCase evalCase);
}
