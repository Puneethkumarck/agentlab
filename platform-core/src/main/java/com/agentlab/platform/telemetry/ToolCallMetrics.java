package com.agentlab.platform.telemetry;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationHandler;

import java.util.regex.Pattern;

import org.springframework.ai.tool.observation.ToolCallingObservationContext;

public class ToolCallMetrics implements ObservationHandler<ToolCallingObservationContext> {

  private static final Pattern ERROR_CODE = Pattern.compile("\"code\"\\s*:\\s*\"AGL-[A-Z]+-\\d+\"");

  private final String agent;
  private final MeterRegistry meters;

  public ToolCallMetrics(String agent, MeterRegistry meters) {
    this.agent = agent;
    this.meters = meters;
  }

  @Override
  public void onStop(ToolCallingObservationContext context) {
    var result = context.getToolCallResult();
    var failed =
        context.getError() != null || (result != null && ERROR_CODE.matcher(result).find());
    Counter.builder("agentlab.tool.calls")
        .description("Tool calls by tool and result")
        .tags(
            "agent",
            agent,
            "tool",
            context.getToolDefinition().name(),
            "result",
            failed ? "error" : "success")
        .register(meters)
        .increment();
  }

  @Override
  public boolean supportsContext(Observation.Context context) {
    return context instanceof ToolCallingObservationContext;
  }
}
