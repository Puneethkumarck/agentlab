package com.agentlab.platform.telemetry;

import com.agentlab.platform.audit.AuditEvent;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.audit.GuardVerdict;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

public class MeteredAuditLog implements AuditLog {

  private final AuditLog delegate;
  private final String agent;
  private final MeterRegistry meters;

  public MeteredAuditLog(AuditLog delegate, String agent, MeterRegistry meters) {
    this.delegate = delegate;
    this.agent = agent;
    this.meters = meters;
  }

  @Override
  public void record(AuditEvent event) {
    delegate.record(event);
    if (event instanceof AuditEvent.GuardDecision decision
        && decision.verdict() != GuardVerdict.PASSED) {
      Counter.builder("agentlab.guard.trips")
          .description("Guard decisions that refused or failed closed")
          .tags(
              "agent", agent,
              "guard", decision.guard(),
              "stage", decision.stage().name(),
              "verdict", decision.verdict().name())
          .register(meters)
          .increment();
    }
  }
}
