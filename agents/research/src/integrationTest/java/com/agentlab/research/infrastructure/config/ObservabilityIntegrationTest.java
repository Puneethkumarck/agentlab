package com.agentlab.research.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.research.ResearchIntegrationTest;

import io.micrometer.registry.otlp.OtlpMeterRegistry;
import io.opentelemetry.exporter.otlp.http.logs.OtlpHttpLogRecordExporter;
import io.opentelemetry.exporter.otlp.http.trace.OtlpHttpSpanExporter;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(
    properties = {
      "AGENTLAB_OTLP_ENABLED=true",
      "OTEL_EXPORTER_OTLP_ENDPOINT=http://collector.invalid:4318"
    })
class ObservabilityIntegrationTest extends ResearchIntegrationTest {

  private static final List<String> CONTENT_SWITCHES =
      List.of(
          "spring.ai.chat.observations.log-prompt",
          "spring.ai.chat.observations.log-completion",
          "spring.ai.chat.client.observations.log-prompt",
          "spring.ai.chat.client.observations.log-completion",
          "spring.ai.tools.observations.include-content");

  @Autowired private ApplicationContext context;
  @Autowired private Environment environment;

  @Test
  void shouldExportSpansPayloadRecordsAndMetricsWhenSwitchedOn() {
    // when
    var spanExporter = context.getBean(OtlpHttpSpanExporter.class);

    // then
    assertThat(spanExporter.toString()).contains("http://collector.invalid:4318/v1/traces");
    assertThat(context.getBean(OtlpHttpLogRecordExporter.class).toString())
        .contains("http://collector.invalid:4318/v1/logs");
    assertThat(context.getBeanNamesForType(OtlpMeterRegistry.class)).hasSize(1);
  }

  @Test
  void shouldTagEveryExportedMeterWithTheAgentsName() {
    // when
    var counter = context.getBean(OtlpMeterRegistry.class).counter("agentlab.test");

    // then
    assertThat(counter.getId().getTag("agent")).isEqualTo("research");
  }

  @Test
  void shouldKeepEveryRun() {
    // when
    var sampling = environment.getProperty("management.tracing.sampling.probability", Double.class);

    // then
    assertThat(sampling).isEqualTo(1.0);
  }

  @Test
  void shouldNeverCapturePromptsCompletionsOrToolContent() {
    // when
    var settings =
        CONTENT_SWITCHES.stream()
            .collect(Collectors.toMap(key -> key, key -> environment.getProperty(key, "")));

    // then
    assertThat(settings)
        .isEqualTo(CONTENT_SWITCHES.stream().collect(Collectors.toMap(key -> key, key -> "false")));
  }
}
