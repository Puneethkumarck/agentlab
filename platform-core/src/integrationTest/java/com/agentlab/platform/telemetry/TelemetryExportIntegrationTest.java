package com.agentlab.platform.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.registry.otlp.OtlpMeterRegistry;
import io.opentelemetry.exporter.otlp.http.logs.OtlpHttpLogRecordExporter;
import io.opentelemetry.exporter.otlp.http.trace.OtlpHttpSpanExporter;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;

@SpringBootTest
class TelemetryExportIntegrationTest {

  @Autowired private ApplicationContext context;
  @Autowired private Environment environment;

  @Test
  void shouldKeepEveryRunAndExportNothingWithoutOtlpSettings() {
    // when
    var spanExporters = context.getBeanNamesForType(OtlpHttpSpanExporter.class);
    var logExporters = context.getBeanNamesForType(OtlpHttpLogRecordExporter.class);
    var otlpMeters = context.getBeanNamesForType(OtlpMeterRegistry.class);

    // then
    assertThat(spanExporters).isEmpty();
    assertThat(logExporters).isEmpty();
    assertThat(otlpMeters).isEmpty();
    assertThat(environment.getProperty("management.tracing.sampling.probability", Double.class))
        .isEqualTo(1.0);
  }
}
