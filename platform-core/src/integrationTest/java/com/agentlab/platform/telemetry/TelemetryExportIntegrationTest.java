package com.agentlab.platform.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.registry.otlp.OtlpMeterRegistry;
import io.opentelemetry.exporter.otlp.http.logs.OtlpHttpLogRecordExporter;
import io.opentelemetry.exporter.otlp.http.trace.OtlpHttpSpanExporter;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;

class TelemetryExportIntegrationTest extends TelemetryIntegrationTest {

  @Autowired private ApplicationContext context;
  @Autowired private Environment environment;

  @Test
  void shouldExportNoTracesWithoutOtlpSettings() {
    // when
    var spanExporters = context.getBeanNamesForType(OtlpHttpSpanExporter.class);

    // then
    assertThat(spanExporters).isEmpty();
  }

  @Test
  void shouldExportNoPayloadRecordsWithoutOtlpSettings() {
    // when
    var logExporters = context.getBeanNamesForType(OtlpHttpLogRecordExporter.class);

    // then
    assertThat(logExporters).isEmpty();
  }

  @Test
  void shouldExportNoMetricsWithoutOtlpSettings() {
    // when
    var otlpMeters = context.getBeanNamesForType(OtlpMeterRegistry.class);

    // then
    assertThat(otlpMeters).isEmpty();
  }

  @Test
  void shouldKeepEveryRunWithoutOtlpSettings() {
    // when
    var sampling = environment.getProperty("management.tracing.sampling.probability", Double.class);

    // then
    assertThat(sampling).isEqualTo(1.0);
  }
}
