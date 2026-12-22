package com.agentlab.regulation.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.opentelemetry.sdk.trace.data.SpanData;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor(access = PRIVATE)
public final class TelemetryFixtures {

  public static double counted(MeterRegistry meters, String name) {
    return meters.find(name).counters().stream().mapToDouble(Counter::count).sum();
  }

  public static List<String> namesBelow(String ancestor, List<SpanData> spans) {
    var top =
        spans.stream()
            .filter(span -> span.getName().equals(ancestor))
            .findFirst()
            .orElseThrow()
            .getSpanId();
    return spans.stream()
        .filter(span -> isBelow(top, span, spans))
        .map(SpanData::getName)
        .sorted()
        .toList();
  }

  private static boolean isBelow(String top, SpanData span, List<SpanData> spans) {
    var parent = span.getParentSpanId();
    return parent.equals(top)
        || spans.stream()
            .filter(other -> other.getSpanId().equals(parent))
            .findFirst()
            .filter(other -> isBelow(top, other, spans))
            .isPresent();
  }
}
