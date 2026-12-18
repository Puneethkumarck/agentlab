package com.agentlab.platform.tool;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.function.FunctionToolCallback;

@NoArgsConstructor(access = PRIVATE)
public final class ToolFixtures {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  public static ToolCallback echoTool(String name) {
    return FunctionToolCallback.<String, String>builder(name, input -> input)
        .description(name)
        .inputType(String.class)
        .build();
  }

  public static ToolError toolError(String json) {
    return JSON.readValue(json, ToolError.class);
  }

  public static final class MissingException extends RuntimeException {

    public MissingException(String message) {
      super(message);
    }
  }

  public static final class PageAndAnswerTools {

    @Tool(name = "page", description = "page")
    public String page(String title) {
      return title;
    }

    @Tool(name = "answer", description = "answer")
    public String answer(String text) {
      return text;
    }
  }
}
