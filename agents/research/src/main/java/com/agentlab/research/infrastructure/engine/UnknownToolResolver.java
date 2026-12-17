package com.agentlab.research.infrastructure.engine;

import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.resolution.ToolCallbackResolver;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class UnknownToolResolver implements ToolCallbackResolver {

  static final List<String> OFFERED_TOOLS =
      List.of(
          ExchangeRateTool.NAME,
          WikipediaTools.SEARCH,
          WikipediaTools.PAGE,
          WeatherTool.NAME,
          FinalAnswerTool.NAME);
  static final String BLANK_NAME = "(blank)";

  private static final JsonMapper JSON = JsonMapper.builder().build();

  @Override
  public ToolCallback resolve(String toolName) {
    log.info("Unknown tool requested tool={}", toolName);
    var definition =
        ToolDefinition.builder()
            .name(toolName.isBlank() ? BLANK_NAME : toolName)
            .description("Not a tool of this agent")
            .inputSchema("{\"type\":\"object\"}")
            .build();
    var result =
        JSON.writeValueAsString(
            ToolError.of(
                ToolErrorCodes.UNKNOWN,
                "There is no tool named " + toolName,
                "Use only these tools: " + String.join(", ", OFFERED_TOOLS) + "."));
    return new ToolCallback() {
      @Override
      public ToolDefinition getToolDefinition() {
        return definition;
      }

      @Override
      public String call(String toolInput) {
        return result;
      }
    };
  }
}
