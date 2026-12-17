package com.agentlab.platform.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;

import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.definition.DefaultToolDefinition;
import org.springframework.ai.tool.observation.ToolCallingObservationContext;

class ToolCallMetricsTest {

  private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
  private final ObservationRegistry observations = ObservationRegistry.create();

  ToolCallMetricsTest() {
    observations.observationConfig().observationHandler(new ToolCallMetrics("research", meters));
  }

  @Test
  void shouldCountToolResultAsSuccess() {
    // when
    call("exchange_rate", "{\"source\":0,\"rate\":0.0851}", null);

    // then
    assertThat(count("exchange_rate", "success")).isEqualTo(1);
  }

  @Test
  void shouldCountResultWithAglErrorCodeAsError() {
    // when
    call("final_answer", "{\"code\":\"AGL-RES-0108\",\"message\":\"cite a source\"}", null);

    // then
    assertThat(count("final_answer", "error")).isEqualTo(1);
  }

  @Test
  void shouldCountThrownToolFailureAsError() {
    // when
    call("weather", null, new IllegalStateException("boom"));

    // then
    assertThat(count("weather", "error")).isEqualTo(1);
  }

  private void call(String tool, String result, Throwable failure) {
    var context =
        ToolCallingObservationContext.builder()
            .toolDefinition(
                DefaultToolDefinition.builder()
                    .name(tool)
                    .description("d")
                    .inputSchema("{}")
                    .build())
            .toolCallArguments("{}")
            .build();
    context.setToolCallResult(result);
    var observation = Observation.createNotStarted("spring.ai.tool", () -> context, observations);
    observation.start();
    if (failure != null) {
      observation.error(failure);
    }
    observation.stop();
  }

  private double count(String tool, String result) {
    return meters
        .counter("agentlab.tool.calls", "agent", "research", "tool", tool, "result", result)
        .count();
  }
}
