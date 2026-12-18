package com.agentlab.research.infrastructure.engine;

import com.agentlab.platform.tool.AgentTools;

import lombok.RequiredArgsConstructor;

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
    return AgentTools.from(
        exchangeRateTool, wikipediaTools, weatherTool, finalAnswerTool.callback());
  }
}
