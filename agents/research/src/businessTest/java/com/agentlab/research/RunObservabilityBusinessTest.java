package com.agentlab.research;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.research.api.model.AskQuestionRequest;
import com.agentlab.research.api.model.ResearchResponse;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.sdk.logs.SdkLoggerProvider;
import io.opentelemetry.sdk.testing.exporter.InMemoryLogRecordExporter;
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.data.SpanData;

import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;

@Import(RunObservabilityBusinessTest.Exporters.class)
@org.springframework.test.context.TestPropertySource(properties = "management.tracing.sampling.probability=1.0")
class RunObservabilityBusinessTest extends BusinessTest {

  @TestConfiguration
  static class Exporters {
    @Bean
    InMemorySpanExporter inMemorySpanExporter() {
      return InMemorySpanExporter.create();
    }

    @Bean
    InMemoryLogRecordExporter inMemoryLogRecordExporter() {
      return InMemoryLogRecordExporter.create();
    }
  }

  @Autowired private InMemorySpanExporter spans;
  @Autowired private ObjectProvider<SdkTracerProvider> tracerProvider;
  @Autowired private ObjectProvider<SdkLoggerProvider> loggerProvider;
  @Autowired private OpenTelemetry openTelemetry;
  @Autowired private Environment environment;

  RunObservabilityBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void probe() {
    // given
    frankfurter.stubLatestRate("NOK", "EUR", "2026-12-16", "0.0851");
    anthropic.stubConversation(
        toolUse("toolu_1", "exchange_rate", "{\"from\":\"NOK\",\"to\":\"EUR\",\"amount\":100}"),
        toolUse("toolu_2", "final_answer", "{\"answer\":\"100 NOK is 8.51 EUR.\",\"citations\":[0]}"));
    spans.reset();

    // when
    client.post().uri("/v1/questions").body(new AskQuestionRequest("What is 100 NOK in EUR today?"))
        .retrieve().body(ResearchResponse.class);
    tracerProvider.ifAvailable(p -> p.forceFlush().join(5, TimeUnit.SECONDS));

    // then
    System.out.println("PROBE loggerProvider=" + loggerProvider.getIfAvailable());
    System.out.println("PROBE openTelemetry=" + openTelemetry.getClass());
    System.out.println("PROBE sampling=" + environment.getProperty("management.tracing.sampling.probability"));
    for (SpanData span : spans.getFinishedSpanItems()) {
      System.out.println("PROBE span name=" + span.getName() + " trace=" + span.getTraceId()
          + " id=" + span.getSpanId() + " parent=" + span.getParentSpanId()
          + " attrs=" + span.getAttributes().asMap().keySet());
    }
    assertThat(spans.getFinishedSpanItems()).isNotEmpty();
  }
}
