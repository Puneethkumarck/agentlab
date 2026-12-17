package com.agentlab.research.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.research.ResearchIntegrationTest;

import io.micrometer.registry.otlp.OtlpMeterRegistry;
import io.opentelemetry.exporter.otlp.http.logs.OtlpHttpLogRecordExporter;
import io.opentelemetry.exporter.otlp.http.trace.OtlpHttpSpanExporter;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(
    properties = {
      "AGENTLAB_OTLP_ENABLED=true",
      "OTEL_EXPORTER_OTLP_ENDPOINT=http://collector.invalid:4318"
    })
class TelemetryExportEnabledIntegrationTest extends ResearchIntegrationTest {

  @Autowired private ApplicationContext context;

  @Test
  void shouldExportTracesPayloadRecordsAndMetricsWhenEnabled() {
    // when
    var spanExporter = context.getBean(OtlpHttpSpanExporter.class);
    var logExporter = context.getBean(OtlpHttpLogRecordExporter.class);
    var otlpMeters = context.getBeanNamesForType(OtlpMeterRegistry.class);

    // then
    assertThat(spanExporter.toString()).contains("http://collector.invalid:4318/v1/traces");
    assertThat(logExporter.toString()).contains("http://collector.invalid:4318/v1/logs");
    assertThat(otlpMeters).hasSize(1);
  }
}
