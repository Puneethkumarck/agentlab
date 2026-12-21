package com.agentlab.platform.telemetry;

import static com.agentlab.platform.telemetry.TelemetryFixtures.toolCalls;
import static com.agentlab.platform.telemetry.ToolCallingFixtures.returning;
import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.ToolResponseMessage.ToolResponse;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;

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
    assertThat(toolCalls(meters, "research", "exchange_rate", "success")).isEqualTo(1);
    assertThat(toolCalls(meters, "research", "final_answer", "error")).isEqualTo(1);
    assertThat(toolCalls(meters, "research", "final_answer", "success")).isZero();
  }

  @Test
  void shouldNotCountUnderANameTheModelMadeUp() {
    // given
    var manager =
        new MeteredToolCallingManager(
            returning(
                new ToolResponse(
                    "c1", "teleport", "{\"code\":\"AGL-RES-0106\",\"message\":\"no tool\"}")),
            "research",
            meters);

    // when
    manager.executeToolCalls(new Prompt("q"), new ChatResponse(List.of()));

    // then
    assertThat(toolCalls(meters, "research", "unknown", "error")).isEqualTo(1);
    assertThat(toolCalls(meters, "research", "teleport", "error")).isZero();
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
}
