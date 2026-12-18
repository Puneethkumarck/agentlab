package com.agentlab.research.infrastructure.engine;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ResearchTools implements ToolCallbackProvider {

  private final ExchangeRateTool exchangeRateTool;
  private final WikipediaTools wikipediaTools;
  private final WeatherTool weatherTool;
  private final FinalAnswerTool finalAnswerTool;

  @Override
  public ToolCallback[] getToolCallbacks() {
    var tools =
        new ArrayList<>(List.of(ToolCallbacks.from(exchangeRateTool, wikipediaTools, weatherTool)));
    tools.add(finalAnswerTool.callback());
    return tools.toArray(ToolCallback[]::new);
  }
}
