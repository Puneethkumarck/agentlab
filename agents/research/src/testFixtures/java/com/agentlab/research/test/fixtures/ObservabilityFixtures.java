package com.agentlab.research.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import io.micrometer.core.instrument.MeterRegistry;
import io.opentelemetry.sdk.trace.data.SpanData;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor(access = PRIVATE)
public final class ObservabilityFixtures {

  public static double runs(MeterRegistry meters, String outcome) {
    return meters.counter("agentlab.runs", "agent", "research", "outcome", outcome).count();
  }

  public static double allGuardTrips(MeterRegistry meters) {
    return meters.find("agentlab.guard.trips").counters().stream()
        .mapToDouble(counter -> counter.count())
        .sum();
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
