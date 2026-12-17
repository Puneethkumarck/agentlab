package com.agentlab.platform.test.model;

import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static com.agentlab.platform.test.model.ScriptedChatModel.toolCall;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.prompt.Prompt;

class ScriptedChatModelTest {

  @Test
  void shouldReplyInScriptOrderAndRecordPrompts() {
    // given
    var model =
        ScriptedChatModel.replying(toolCall("call-1", "lookup", "{\"key\":\"a\"}"), text("done"));
    var first = new Prompt("first");
    var second = new Prompt("second");

    // when
    var firstReply = model.call(first);
    var secondReply = model.call(second);

    // then
    assertThat(firstReply.getResult().getOutput().getToolCalls())
        .containsExactly(new ToolCall("call-1", "function", "lookup", "{\"key\":\"a\"}"));
    assertThat(secondReply.getResult().getOutput().getText()).isEqualTo("done");
    assertThat(model.prompts()).containsExactly(first, second);
  }

  @Test
  void shouldFailWhenScriptIsExhausted() {
    // given
    var model = ScriptedChatModel.replying(text("only"));
    model.call(new Prompt("first"));

    // when/then
    assertThatThrownBy(() -> model.call(new Prompt("second")))
        .isInstanceOf(ScriptExhaustedException.class)
        .hasMessage("The scripted model has no response left for call 2");
  }

  @Test
  void shouldOfferToolCallingOptionsByDefault() {
    // given
    var model = ScriptedChatModel.replying(List.of());

    // when
    var options = model.getOptions();

    // then
    assertThat(options)
        .isInstanceOf(org.springframework.ai.model.tool.ToolCallingChatOptions.class);
  }
}
