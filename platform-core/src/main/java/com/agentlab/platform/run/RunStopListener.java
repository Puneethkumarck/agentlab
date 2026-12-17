package com.agentlab.platform.run;

/** Told once, when a run's stop outcome is first set, by a stop rule or a guard trip. */
@FunctionalInterface
public interface RunStopListener {

  RunStopListener NONE = (runId, outcome, usage) -> {};

  void stopped(RunId runId, RunOutcome outcome, RunUsage usage);
}
