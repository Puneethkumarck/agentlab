package com.agentlab.platform.test.model;

import static com.agentlab.platform.test.model.FinalAnswerFixtures.ANSWER_HOLDER;
import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static com.agentlab.platform.test.model.ScriptedChatModel.toolCall;
import static com.agentlab.platform.test.model.ScriptedChatModel.toolCalls;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.model.FinalAnswerFixtures.Answer;
import com.agentlab.platform.test.model.FinalAnswerFixtures.Tools;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;

class ReturnDirectFinalAnswerTest {
  @Test
  void shouldEndFrameworkLoopWhenFinalAnswerToolIsCalled() {
    // given
    var model =
        ScriptedChatModel.replying(
            toolCall("call-1", "lookup", "{\"key\":\"rate\"}"),
            toolCall("call-2", "final_answer", "{\"answer\":{\"text\":\"0.085\",\"source\":0}}"),
            text("never reached"));
    var holder = new AtomicReference<Answer>();

    // when
    ChatClient.create(model)
        .prompt("What is the rate?")
        .tools(new Tools())
        .toolContext(Map.of(ANSWER_HOLDER, holder))
        .call()
        .chatResponse();

    // then
    assertThat(model.prompts()).hasSize(2);
    assertThat(holder.get()).isEqualTo(new Answer("0.085", 0));
  }

  @Test
  void shouldContinueLoopWhenFinalAnswerComesWithAnotherToolCall() {
    // given
    var model =
        ScriptedChatModel.replying(
            toolCalls(
                new ToolCall("call-1", "function", "lookup", "{\"key\":\"rate\"}"),
                new ToolCall(
                    "call-2",
                    "function",
                    "final_answer",
                    "{\"answer\":{\"text\":\"0.085\",\"source\":0}}")),
            text("done"));
    var holder = new AtomicReference<Answer>();

    // when
    ChatClient.create(model)
        .prompt("What is the rate?")
        .tools(new Tools())
        .toolContext(Map.of(ANSWER_HOLDER, holder))
        .call()
        .chatResponse();

    // then
    assertThat(model.prompts()).hasSize(2);
    assertThat(holder.get()).isEqualTo(new Answer("0.085", 0));
  }
}
