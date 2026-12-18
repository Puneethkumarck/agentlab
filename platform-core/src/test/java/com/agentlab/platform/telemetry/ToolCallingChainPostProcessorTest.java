package com.agentlab.platform.telemetry;

import static com.agentlab.platform.telemetry.ToolCallingFixtures.REJECTED;
import static com.agentlab.platform.telemetry.ToolCallingFixtures.lastResponse;
import static com.agentlab.platform.telemetry.ToolCallingFixtures.recording;
import static com.agentlab.platform.telemetry.ToolCallingFixtures.returning;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.guard.FencingToolCallingManager;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.ToolResponseMessage.ToolResponse;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingManager;

class ToolCallingChainPostProcessorTest {

  private final SimpleMeterRegistry meters = new SimpleMeterRegistry();

  @Test
  void shouldMeterOutermostFenceNextAndApplyAgentDecoratorsInnermostInOrder() {
    // given
    var applied = new ArrayList<String>();
    var processor =
        new ToolCallingChainPostProcessor(
            "research",
            () -> meters,
            () ->
                List.of(recording("first", applied, null), recording("second", applied, REJECTED)));
    var wrapped =
        (ToolCallingManager)
            processor.postProcessAfterInitialization(
                returning(new ToolResponse("c1", "final_answer", "{\"answer\":\"x\"}")),
                "toolCallingManager");

    // when
    var result = wrapped.executeToolCalls(new Prompt("q"), new ChatResponse(List.of()));

    // then
    assertThat(wrapped).isInstanceOf(MeteredToolCallingManager.class);
    assertThat(applied).containsExactly("first", "second");
    assertThat(lastResponse(result))
        .startsWith("<" + FencingToolCallingManager.TAG)
        .contains("AGL-RES-0108");
    assertThat(count("final_answer", "error")).isEqualTo(1);
    assertThat(count("final_answer", "success")).isZero();
  }

  @Test
  void shouldLeaveAnAlreadyMeteredManagerAlone() {
    // given
    var processor = new ToolCallingChainPostProcessor("research", () -> meters, List::of);
    var metered = new MeteredToolCallingManager(returning(), "research", meters);

    // when
    var kept = processor.postProcessAfterInitialization(metered, "metered");

    // then
    assertThat(kept).isSameAs(metered);
  }

  @Test
  void shouldLeaveOtherBeansAlone() {
    // given
    var processor = new ToolCallingChainPostProcessor("research", () -> meters, List::of);
    var other = new Object();

    // when
    var kept = processor.postProcessAfterInitialization(other, "other");

    // then
    assertThat(kept).isSameAs(other);
  }

  private double count(String tool, String result) {
    return meters
        .counter("agentlab.tool.calls", "agent", "research", "tool", tool, "result", result)
        .count();
  }
}
