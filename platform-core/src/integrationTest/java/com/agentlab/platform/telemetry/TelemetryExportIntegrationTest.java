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
  void shouldKeepEveryRunAndExportNothingWithoutOtlpSettings() {
    // when/then
    assertThat(context.getBeanNamesForType(OtlpHttpSpanExporter.class)).isEmpty();
    assertThat(context.getBeanNamesForType(OtlpHttpLogRecordExporter.class)).isEmpty();
    assertThat(context.getBeanNamesForType(OtlpMeterRegistry.class)).isEmpty();
    assertThat(environment.getProperty("management.tracing.sampling.probability", Double.class))
        .isEqualTo(1.0);
  }
}
