package com.agentlab.platform.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.registry.otlp.OtlpMeterRegistry;
import io.opentelemetry.exporter.otlp.http.logs.OtlpHttpLogRecordExporter;
import io.opentelemetry.exporter.otlp.http.trace.OtlpHttpSpanExporter;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
  @Autowired private OtlpMeterRegistry otlp;

  @Test
  void shouldExportTracesWhenEnabled() {
    // when
    var spanExporter = context.getBean(OtlpHttpSpanExporter.class);

    // then
    assertThat(spanExporter.toString()).contains("http://collector.invalid:4318/v1/traces");
  }

  @Test
  void shouldExportPayloadRecordsWhenEnabled() {
    // when
    var logExporter = context.getBean(OtlpHttpLogRecordExporter.class);

    // then
    assertThat(logExporter.toString()).contains("http://collector.invalid:4318/v1/logs");
  }

  @Test
  void shouldExportMetricsWhenEnabled() {
    // when
    var otlpMeters = context.getBeanNamesForType(OtlpMeterRegistry.class);

    // then
    assertThat(otlpMeters).hasSize(1);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"agentlab.run", "agentlab.screening", "gen_ai.client.operation", "spring.ai.tool"})
  void shouldExportBucketsOfTimes(String name) {
    // when
    var buckets = otlp.timer(name).takeSnapshot().histogramCounts();

    // then
    assertThat(buckets).hasSizeGreaterThan(10);
  }

  @ParameterizedTest
  @ValueSource(strings = {"agentlab.run.steps", "agentlab.run.tokens", "agentlab.run.cost"})
  void shouldExportNoBucketsOfAmounts(String name) {
    // when
    var buckets = otlp.summary(name).takeSnapshot().histogramCounts();

    // then
    assertThat(buckets).isEmpty();
  }
}
