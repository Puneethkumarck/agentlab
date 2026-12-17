package com.agentlab.platform.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage.ToolResponse;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallDecisions;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.tool.definition.ToolDefinition;

class MeteredToolCallingManagerTest {

  private final SimpleMeterRegistry meters = new SimpleMeterRegistry();

  @Test
  void shouldCountEachToolResultTheModelReceivesBySuccessOrErrorCode() {
    // given
    var manager =
        new MeteredToolCallingManager(
            returning(
                new ToolResponse("c1", "exchange_rate", "{\"source\":0,\"rate\":0.0851}"),
                new ToolResponse(
                    "c2",
                    "final_answer",
                    "{\"code\":\"AGL-RES-0108\",\"message\":\"cite a fetched source\"}")),
            "research",
            meters);

    // when
    var result = manager.executeToolCalls(new Prompt("q"), new ChatResponse(List.of()));

    // then
    assertThat(result.conversationHistory()).hasSize(2);
    assertThat(count("exchange_rate", "success")).isEqualTo(1);
    assertThat(count("final_answer", "error")).isEqualTo(1);
    assertThat(count("final_answer", "success")).isZero();
  }

  @Test
  void shouldCountNothingWhenNoToolRan() {
    // given
    var manager = new MeteredToolCallingManager(returning(), "research", meters);

    // when
    manager.executeToolCalls(new Prompt("q"), new ChatResponse(List.of()));

    // then
    assertThat(meters.find("agentlab.tool.calls").counters()).isEmpty();
  }

  private double count(String tool, String result) {
    return meters
        .counter("agentlab.tool.calls", "agent", "research", "tool", tool, "result", result)
        .count();
  }

  private static ToolCallingManager returning(ToolResponse... responses) {
    List<Message> history =
        responses.length == 0
            ? List.of(new AssistantMessage("done"))
            : List.of(
                new AssistantMessage("calling"),
                ToolResponseMessage.builder().responses(List.of(responses)).build());
    var result = ToolExecutionResult.builder().conversationHistory(history).build();
    return new ToolCallingManager() {
      @Override
      public List<ToolDefinition> resolveToolDefinitions(ToolCallingChatOptions options) {
        return List.of();
      }

      @Override
      public ToolExecutionResult executeToolCalls(Prompt prompt, ChatResponse response) {
        return result;
      }

      @Override
      public ToolExecutionResult executeToolCalls(
          Prompt prompt, ChatResponse response, ToolCallDecisions decisions) {
        return result;
      }
    };
  }
}
