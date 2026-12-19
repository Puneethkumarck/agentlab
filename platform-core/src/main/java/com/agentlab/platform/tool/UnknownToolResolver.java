package com.agentlab.platform.tool;

import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.json.JsonMapper;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.resolution.ToolCallbackResolver;

@Slf4j
public class UnknownToolResolver implements ToolCallbackResolver {

  static final String BLANK_NAME = "(blank)";

  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final ToolErrorCodes codes;
  private final Supplier<List<ToolCallbackProvider>> providers;
  private final Supplier<List<ToolCallback>> callbacks;

  public UnknownToolResolver(
      ToolErrorCodes codes,
      Supplier<List<ToolCallbackProvider>> providers,
      Supplier<List<ToolCallback>> callbacks) {
    this.codes = codes;
    this.providers = providers;
    this.callbacks = callbacks;
  }

  @Override
  public ToolCallback resolve(String toolName) {
    log.info("Unknown tool requested code={}", codes.unknownTool());
    var definition =
        ToolDefinition.builder()
            .name(toolName.isBlank() ? BLANK_NAME : toolName)
            .description("Not a tool of this agent")
            .inputSchema("{\"type\":\"object\"}")
            .build();
    var result =
        JSON.writeValueAsString(
            ToolError.of(
                codes.unknownTool(),
                "There is no tool named " + toolName,
                "Use only these tools: " + String.join(", ", registeredTools()) + "."));
    return new ToolCallback() {
      @Override
      public ToolDefinition getToolDefinition() {
        return definition;
      }

      @Override
      public String call(String toolInput) {
        return result;
      }

      @Override
      public String call(String toolInput, @Nullable ToolContext context) {
        return result;
      }
    };
  }

  void requireTools() {
    if (registeredTools().isEmpty()) {
      throw new IllegalStateException(
          "No tools to name in the unknown-tool reply; register the agent's tools as a"
              + " ToolCallbackProvider or ToolCallback bean");
    }
  }

  private List<String> registeredTools() {
    return Stream.concat(
            providers.get().stream()
                .flatMap(provider -> Arrays.stream(provider.getToolCallbacks())),
            callbacks.get().stream())
        .map(callback -> callback.getToolDefinition().name())
        .distinct()
        .sorted()
        .toList();
  }
}
