package com.agentlab.platform.test.model;

import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static com.agentlab.platform.test.model.ScriptedChatModel.toolCall;
import static com.agentlab.platform.test.model.ScriptedChatModel.toolCalls;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;

class ReturnDirectFinalAnswerTest {

  private static final String ANSWER_HOLDER = "answer";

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

  record Answer(String text, int source) {}

  static class Tools {

    @Tool(name = "lookup", description = "Looks a value up.")
    String lookup(String key) {
      return key + "=0.085";
    }

    @Tool(name = "final_answer", description = "Gives the final answer.", returnDirect = true)
    // the test always stores an AtomicReference<Answer> under this key
    @SuppressWarnings("unchecked")
    String finalAnswer(Answer answer, ToolContext context) {
      ((AtomicReference<Answer>) context.getContext().get(ANSWER_HOLDER)).set(answer);
      return "recorded";
    }
  }
}
