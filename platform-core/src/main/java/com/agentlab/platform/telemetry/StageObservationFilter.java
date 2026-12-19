package com.agentlab.platform.telemetry;

import com.agentlab.platform.stage.StageCaller;

import io.micrometer.common.KeyValue;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationFilter;

import org.springframework.ai.chat.observation.ChatModelObservationContext;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

public class StageObservationFilter implements ObservationFilter {

  public static final String STAGE = "agentlab.stage";

  @Override
  public Observation.Context map(Observation.Context context) {
    if (context instanceof ChatModelObservationContext chat
        && chat.getRequest().getOptions() instanceof ToolCallingChatOptions options
        && options.getToolContext() != null
        && options.getToolContext().get(StageCaller.STAGE_KEY) instanceof String stage) {
      context.addHighCardinalityKeyValue(KeyValue.of(STAGE, stage));
    }
    return context;
  }
}
