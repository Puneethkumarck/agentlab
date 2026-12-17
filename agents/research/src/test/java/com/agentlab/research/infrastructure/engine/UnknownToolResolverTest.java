package com.agentlab.research.infrastructure.engine;

import static org.assertj.core.api.Assertions.assertThat;

import tools.jackson.databind.json.JsonMapper;

import org.junit.jupiter.api.Test;

class UnknownToolResolverTest {

  @Test
  void shouldAnswerUnknownToolWithCodedErrorNamingOfferedTools() {
    // given
    var callback = new UnknownToolResolver().resolve("teleport");

    // when
    var result = JsonMapper.builder().build().readValue(callback.call("{}"), ToolError.class);

    // then
    assertThat(result)
        .isEqualTo(
            ToolError.of(
                "AGL-RES-0106",
                "There is no tool named teleport",
                "Use only these tools: exchange_rate, wiki_search, wiki_page, weather, final_answer."));
    assertThat(callback.getToolDefinition().name()).isEqualTo("teleport");
  }

  @Test
  void shouldAnswerBlankToolNameInsteadOfFailing() {
    // given
    var callback = new UnknownToolResolver().resolve("");

    // when
    var result = JsonMapper.builder().build().readValue(callback.call("{}"), ToolError.class);

    // then
    assertThat(result)
        .isEqualTo(
            ToolError.of(
                "AGL-RES-0106",
                "There is no tool named ",
                "Use only these tools: exchange_rate, wiki_search, wiki_page, weather, final_answer."));
  }
}
