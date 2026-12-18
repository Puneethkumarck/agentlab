package com.agentlab.research.test.fixtures;

import static lombok.AccessLevel.PRIVATE;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.telemetry.PayloadRecorder;

import io.micrometer.core.instrument.MeterRegistry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.sdk.logs.SdkLoggerProvider;
import io.opentelemetry.sdk.logs.data.LogRecordData;
import io.opentelemetry.sdk.testing.exporter.InMemoryLogRecordExporter;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.data.SpanData;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.concurrent.TimeUnit;

@NoArgsConstructor(access = PRIVATE)
public final class ObservabilityFixtures {

  public static void flush(SdkTracerProvider tracerProvider, SdkLoggerProvider loggerProvider) {
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    loggerProvider.forceFlush().join(5, TimeUnit.SECONDS);
  }

  public static double runs(MeterRegistry meters, String outcome) {
    return meters.counter("agentlab.runs", "agent", "research", "outcome", outcome).count();
  }

  public static double allGuardTrips(MeterRegistry meters) {
    return meters.find("agentlab.guard.trips").counters().stream()
        .mapToDouble(counter -> counter.count())
        .sum();
  }

  public static LogRecordData referenced(SpanData span, InMemoryLogRecordExporter records) {
    var id = span.getAttributes().get(AttributeKey.stringKey(PayloadRecorder.REF));
    assertThat(span.getAttributes().get(AttributeKey.stringKey(PayloadRecorder.BYTES)))
        .isNotBlank();
    return records.getFinishedLogRecordItems().stream()
        .filter(record ->
            id.equals(record.getAttributes().get(AttributeKey.stringKey(PayloadRecorder.ID))))
        .findFirst()
        .orElseThrow();
  }

  public static boolean isDescendant(SpanData span, SpanData ancestor, List<SpanData> spans) {
    var current = span;
    while (current != null) {
      if (current.getParentSpanId().equals(ancestor.getSpanId())) {
        return true;
      }
      var parentId = current.getParentSpanId();
      current = spans.stream().filter(s -> s.getSpanId().equals(parentId)).findFirst().orElse(null);
    }
    return false;
  }
}
