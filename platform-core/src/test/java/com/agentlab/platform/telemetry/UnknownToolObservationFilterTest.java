package com.agentlab.platform.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.common.KeyValue;
import io.micrometer.observation.Observation;

import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.observation.ToolCallingObservationContext;

class UnknownToolObservationFilterTest {

  private static final KeyValue NAME = KeyValue.of("spring.ai.tool.definition.name", "teleport");

  private final UnknownToolObservationFilter filter = new UnknownToolObservationFilter();

  @Test
  void shouldNotKeepANameTheModelMadeUp() {
    // given
    var call =
        ToolCallingObservationContext.builder()
            .toolDefinition(
                ToolDefinition.builder().name("teleport").inputSchema("{}").description("").build())
            .toolCallResult("{\"code\":\"AGL-TST-0106\",\"message\":\"no tool\"}")
            .build();
    call.addLowCardinalityKeyValue(NAME);

    // when
    var mapped = filter.map(call);

    // then
    assertThat(mapped.getLowCardinalityKeyValue(NAME.getKey()).getValue()).isEqualTo("unknown");
  }

  @Test
  void shouldKeepTheNameOfAToolThatFailed() {
    // given
    var call =
        ToolCallingObservationContext.builder()
            .toolDefinition(
                ToolDefinition.builder().name("teleport").inputSchema("{}").description("").build())
            .toolCallResult("{\"code\":\"AGL-TST-0103\",\"message\":\"away\"}")
            .build();
    call.addLowCardinalityKeyValue(NAME);

    // when
    var mapped = filter.map(call);

    // then
    assertThat(mapped.getLowCardinalityKeyValue(NAME.getKey())).isEqualTo(NAME);
  }

  @Test
  void shouldLeaveOtherObservationsAlone() {
    // given
    var context = new Observation.Context();

    // when
    var mapped = filter.map(context);

    // then
    assertThat(mapped.getLowCardinalityKeyValues()).isEmpty();
  }
}
