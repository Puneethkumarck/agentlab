package com.agentlab.platform.audit;

import com.agentlab.platform.run.RunOutcome;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import org.jspecify.annotations.Nullable;

/** One audit record. It never carries the text a guard checked (AG-G9, AG-G6). */
public sealed interface AuditEvent {

  @JsonProperty("event")
  String event();

  String runId();

  @JsonPropertyOrder({"event", "runId", "stage", "guard", "verdict", "rule"})
  record GuardDecision(
      String runId, GuardStage stage, String guard, GuardVerdict verdict, @Nullable String rule)
      implements AuditEvent {

    @Override
    public String event() {
      return "guard_decision";
    }
  }

  @JsonPropertyOrder({"event", "runId", "outcome", "steps", "tokens", "elapsedMillis"})
  record RunStopped(String runId, RunOutcome outcome, int steps, long tokens, long elapsedMillis)
      implements AuditEvent {

    @Override
    public String event() {
      return "run_stopped";
    }
  }
}
