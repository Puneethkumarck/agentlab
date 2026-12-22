package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static com.agentlab.regulation.test.fixtures.TelemetryFixtures.counted;
import static com.agentlab.regulation.test.fixtures.TelemetryFixtures.finishedSpans;
import static com.agentlab.regulation.test.fixtures.TelemetryFixtures.namesBelow;
import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.MeterRegistry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import io.opentelemetry.sdk.trace.SdkTracerProvider;

import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

@Import(RunTelemetryBusinessTest.Exporters.class)
abstract class RunTelemetryBusinessTest extends BusinessTest {

  @TestConfiguration
  static class Exporters {
    @Bean
    InMemorySpanExporter inMemorySpanExporter() {
      return InMemorySpanExporter.create();
    }
  }

  @Autowired private InMemorySpanExporter spans;
  @Autowired private SdkTracerProvider tracerProvider;
  @Autowired private MeterRegistry meters;

  private final List<String> spansOfTheEngine;

  protected RunTelemetryBusinessTest(int port, List<String> spansOfTheEngine) {
    super(port);
    this.spansOfTheEngine = spansOfTheEngine;
  }

  @BeforeEach
  void clearSpans() {
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    spans.reset();
  }

  @Test
  void shouldTraceAndCountEachModelCallAndLookup() {
    // given
    anthropic.stubConversation(
        read("toolu_1", "lantern:3(1)(a)"), claims("toolu_2", "lantern:3(1)(a)"));
    var runsBefore = counted(meters, "agentlab.runs");
    var lookupsBefore = counted(meters, "agentlab.tool.calls");

    // when
    ask(QUESTION);

    // then
    var finished = finishedSpans(tracerProvider, spans);
    assertThat(namesBelow("regulation run", finished))
        .filteredOn(name -> name.startsWith("chat ") || name.startsWith("execute_tool "))
        .containsExactly(
            "chat claude-opus-5-5",
            "chat claude-opus-5-5",
            "execute_tool final_answer",
            "execute_tool read_provision");
    assertThat(namesBelow("regulation run", finished))
        .filteredOn(name -> name.contains("chat_client") || name.contains("tool"))
        .filteredOn(name -> !name.startsWith("execute_tool "))
        .containsExactlyElementsOf(spansOfTheEngine);
    assertThat(finished)
        .filteredOn(span -> span.getName().equals("regulation run"))
        .singleElement()
        .extracting(
            span -> span.getAttributes().get(AttributeKey.stringKey("agentlab.run.outcome")),
            span -> span.getAttributes().get(AttributeKey.stringKey("agentlab.run.steps")),
            span -> span.getAttributes().get(AttributeKey.stringKey("agentlab.run.cost_usd")))
        .containsExactly("ANSWERED", "2", "0.0016");
    assertThat(counted(meters, "agentlab.runs")).isEqualTo(runsBefore + 1);
    assertThat(counted(meters, "agentlab.tool.calls")).isEqualTo(lookupsBefore + 2);
  }
}
