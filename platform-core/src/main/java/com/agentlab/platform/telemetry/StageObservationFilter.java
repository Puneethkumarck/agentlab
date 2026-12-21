package com.agentlab.platform.telemetry;

import com.agentlab.platform.advisor.ModelReplies;
import com.agentlab.platform.run.ModelPrices;
import com.agentlab.platform.stage.StageCaller;

import io.micrometer.common.KeyValue;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationFilter;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

import org.springframework.ai.chat.observation.ChatModelObservationContext;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

@RequiredArgsConstructor
public class StageObservationFilter implements ObservationFilter {

  public static final String STAGE = "agentlab.stage";
  public static final String COST = "agentlab.call.cost_usd";

  private final ModelPrices prices;

  @Override
  public Observation.Context map(Observation.Context context) {
    if (context instanceof ChatModelObservationContext chat
        && chat.getRequest().getOptions() instanceof ToolCallingChatOptions options
        && options.getToolContext() != null
        && options.getToolContext().get(StageCaller.STAGE_KEY) instanceof String stage) {
      context.addHighCardinalityKeyValue(KeyValue.of(STAGE, stage));
      costOf(chat).ifPresent(cost -> context.addHighCardinalityKeyValue(KeyValue.of(COST, cost)));
    }
    return context;
  }

  private Optional<String> costOf(ChatModelObservationContext chat) {
    var reply = chat.getResponse();
    if (reply == null) {
      return Optional.empty();
    }
    return ModelReplies.model(chat.getRequest(), reply)
        .map(prices.byModel()::get)
        .map(price -> price.cost(ModelReplies.usage(reply)).toPlainString());
  }
}
