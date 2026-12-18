package com.agentlab.platform.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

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
class TelemetryExportEnabledIntegrationTest extends TelemetryIntegrationTest {

  @Autowired private ApplicationContext context;

  @Test
  void shouldExportTracesPayloadRecordsAndMetricsWhenEnabled() {
    // when/then
    assertThat(context.getBean(OtlpHttpSpanExporter.class).toString())
        .contains("http://collector.invalid:4318/v1/traces");
    assertThat(context.getBean(OtlpHttpLogRecordExporter.class).toString())
        .contains("http://collector.invalid:4318/v1/logs");
    assertThat(context.getBeanNamesForType(OtlpMeterRegistry.class)).hasSize(1);
  }
}
