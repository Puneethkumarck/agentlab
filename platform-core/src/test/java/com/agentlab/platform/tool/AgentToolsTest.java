package com.agentlab.platform.tool;

import static com.agentlab.platform.tool.ToolFixtures.echoTool;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.tool.ToolFixtures.PageAndAnswerTools;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

class AgentToolsTest {

  @Test
  void shouldSortCallbacksByNameWhateverOrderTheSourcesGiveThem() {
    // given
    var sources = new Object[] {echoTool("search"), new PageAndAnswerTools()};

    // when
    var tools = AgentTools.from(sources);

    // then
    assertThat(Arrays.stream(tools).map(tool -> tool.getToolDefinition().name()))
        .containsExactly("answer", "page", "search");
  }

  @Test
  void shouldFailNamingToolWhenTwoSourcesGiveTheSameName() {
    // when/then
    assertThatThrownBy(() -> AgentTools.from(echoTool("page"), new PageAndAnswerTools()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("page");
  }
}
