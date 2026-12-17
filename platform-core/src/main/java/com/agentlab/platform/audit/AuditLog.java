package com.agentlab.platform.audit;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.run.RunStopListener;
import com.agentlab.platform.run.RunUsage;

/** Where guard decisions and run stops are written, each with its run ID (AG-G9). */
public interface AuditLog extends RunStopListener {

  void record(AuditEvent event);

  @Override
  default void stopped(RunId runId, RunOutcome outcome, RunUsage usage) {
    record(
        new AuditEvent.RunStopped(
            runId.toString(), outcome, usage.steps(), usage.tokens(), usage.elapsed().toMillis()));
  }
}
