package com.agentlab.platform.telemetry;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.TimeGauge;
import io.micrometer.core.instrument.binder.MeterBinder;

import java.util.concurrent.TimeUnit;

public class ObjectiveMeters implements MeterBinder {

  private final AgentObjectiveProperties objective;

  public ObjectiveMeters(AgentObjectiveProperties objective) {
    this.objective = objective;
  }

  @Override
  public void bindTo(MeterRegistry meters) {
    Gauge.builder("agentlab.objective.success", objective::success)
        .description("The share of runs that should end answered or not found")
        .register(meters);
    TimeGauge.builder(
            "agentlab.objective.p95", () -> objective.p95().toMillis(), TimeUnit.MILLISECONDS)
        .description("The time within which 95 of 100 runs should end")
        .register(meters);
  }
}
