package com.agentlab.platform.run;

@FunctionalInterface
public interface RunStopListener {

  RunStopListener NONE = (runId, outcome, usage) -> {};

  void stopped(RunId runId, RunOutcome outcome, RunUsage usage);
}
