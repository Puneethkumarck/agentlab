package com.agentlab.platform.audit;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.run.RunStopListener;
import com.agentlab.platform.run.RunUsage;

public interface AuditLog extends RunStopListener {

  void record(AuditEvent event);

  @Override
  default void stopped(RunId runId, RunOutcome outcome, RunUsage usage) {
    record(
        new AuditEvent.RunStopped(
            runId.toString(), outcome, usage.steps(), usage.tokens(), usage.elapsed().toMillis()));
  }
}
