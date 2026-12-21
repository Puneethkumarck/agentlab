package com.agentlab.platform.tool;

import static com.agentlab.platform.advisor.ChatClientFixtures.client;
import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static com.agentlab.platform.tool.ToolFixtures.echoTool;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.test.model.ScriptedChatModel;
import com.agentlab.platform.tool.ToolFixtures.PageAndAnswerTools;

import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.tool.ToolCallbackProvider;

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

  @Test
  void shouldExpandToolCallbackProviderAndSortItsCallbacksWithTheRest() {
    // given
    var provider = ToolCallbackProvider.from(echoTool("search"), echoTool("answer"));

    // when
    var tools = AgentTools.from(provider, echoTool("page"));

    // then
    assertThat(Arrays.stream(tools).map(tool -> tool.getToolDefinition().name()))
        .containsExactly("answer", "page", "search");
  }

  @Test
  void shouldGiveTheModelTheToolsInTheOrderTheyArePassed() {
    // given
    var model = ScriptedChatModel.replying(text("done"));
    var tools = AgentTools.from(echoTool("search"), new PageAndAnswerTools());

    // when
    AgentTools.passTo(client(model).prompt().user("question"), tools).call().content();

    // then
    assertThat(
            ((ToolCallingChatOptions) model.prompts().getFirst().getOptions()).getToolCallbacks())
        .containsExactly(tools);
  }
}
