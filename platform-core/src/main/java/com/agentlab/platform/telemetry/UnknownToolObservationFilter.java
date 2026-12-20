package com.agentlab.platform.telemetry;

import io.micrometer.common.KeyValue;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationFilter;

import org.springframework.ai.tool.observation.ToolCallingObservationContext;

public class UnknownToolObservationFilter implements ObservationFilter {

  private static final KeyValue UNKNOWN =
      KeyValue.of("spring.ai.tool.definition.name", ToolResults.UNKNOWN);

  @Override
  public Observation.Context map(Observation.Context context) {
    if (context instanceof ToolCallingObservationContext call
        && ToolResults.isUnknownTool(call.getToolCallResult())) {
      context.addLowCardinalityKeyValue(UNKNOWN);
    }
    return context;
  }
}
