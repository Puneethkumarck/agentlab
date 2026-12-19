package com.agentlab.platform.tool;

import static com.agentlab.platform.tool.ToolFixtures.echoTool;
import static org.assertj.core.api.Assertions.assertThat;

import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

class UnknownToolResolverTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final UnknownToolResolver resolver =
      new UnknownToolResolver(
          new ToolErrorCodes("TST"),
          () -> List.of(ToolCallbackProvider.from(echoTool("search"), echoTool("page"))),
          () -> List.of(echoTool("answer"), echoTool("page")));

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
                "Use only these tools: answer, page, search."));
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
                "Use only these tools: answer, page, search."));
    assertThat(callback.getToolDefinition().name()).isEqualTo("(blank)");
  }

  @Test
  void shouldNameToolsInTheSameOrderWhateverOrderTheProviderGivesThem() {
    // given
    var reversed =
        new UnknownToolResolver(
            new ToolErrorCodes("TST"),
            () -> List.of(ToolCallbackProvider.from(echoTool("page"), echoTool("search"))),
            () -> List.of(echoTool("page"), echoTool("answer")));

    // when
    var reply = reversed.resolve("teleport").call("{}");

    // then
    assertThat(reply).isEqualTo(resolver.resolve("teleport").call("{}"));
  }

  @Test
  @ExtendWith(OutputCaptureExtension.class)
  void shouldLogTheCodeAndNotTheNameTheModelMadeUp(CapturedOutput output) {
    // given
    var callback = resolver.resolve("teleport");

    // when
    var result = callback.call("{}", new ToolContext(Map.of()));

    // then
    assertThat(result).contains("There is no tool named teleport");
    assertThat(output.getAll()).contains("AGL-TST-0106").doesNotContain("teleport");
  }
}
