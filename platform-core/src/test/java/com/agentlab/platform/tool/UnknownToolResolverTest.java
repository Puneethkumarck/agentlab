package com.agentlab.platform.tool;

import static org.assertj.core.api.Assertions.assertThat;

import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.function.FunctionToolCallback;

class UnknownToolResolverTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final UnknownToolResolver resolver =
      new UnknownToolResolver(
          new ToolErrorCodes("TST"),
          () -> List.of(ToolCallbackProvider.from(tool("search"), tool("page"))),
          () -> List.of(tool("answer"), tool("page")));

  @Test
  void shouldAnswerUnknownToolWithCodedErrorNamingRegisteredTools() {
    // given
    var callback = resolver.resolve("teleport");

    // when
    var result = JSON.readValue(callback.call("{}"), ToolError.class);

    // then
    assertThat(result)
        .isEqualTo(
            ToolError.of(
                "AGL-TST-0106",
                "There is no tool named teleport",
                "Use only these tools: search, page, answer."));
    assertThat(callback.getToolDefinition().name()).isEqualTo("teleport");
  }

  @Test
  void shouldAnswerBlankToolNameInsteadOfFailing() {
    // given
    var callback = resolver.resolve("");

    // when
    var result = JSON.readValue(callback.call("{}"), ToolError.class);

    // then
    assertThat(result)
        .isEqualTo(
            ToolError.of(
                "AGL-TST-0106",
                "There is no tool named ",
                "Use only these tools: search, page, answer."));
    assertThat(callback.getToolDefinition().name()).isEqualTo("(blank)");
  }

  private static ToolCallback tool(String name) {
    return FunctionToolCallback.<String, String>builder(name, input -> input)
        .description(name)
        .inputType(String.class)
        .build();
  }
}
