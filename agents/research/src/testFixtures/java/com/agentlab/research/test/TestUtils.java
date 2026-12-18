package com.agentlab.research.test;

import static com.agentlab.research.test.fixtures.ModelRequestFixtures.ephemeral;
import static lombok.AccessLevel.PRIVATE;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.telemetry.PayloadRecorder;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.sdk.logs.SdkLoggerProvider;
import io.opentelemetry.sdk.logs.data.LogRecordData;
import io.opentelemetry.sdk.testing.exporter.InMemoryLogRecordExporter;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.data.SpanData;
import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;

@NoArgsConstructor(access = PRIVATE)
public final class TestUtils {

  public static void assertCacheBreakpoints(JsonNode request) {
    var system = request.get("system");
    assertThat(system.isArray()).as("system sent as blocks").isTrue();
    assertThat(ephemeral(system.get(system.size() - 1))).as("system block cached").isTrue();
    var tools = request.get("tools");
    assertThat(ephemeral(tools.get(tools.size() - 1))).as("last tool cached").isTrue();
  }

  public static void assertSameCachedPrefix(JsonNode first, JsonNode second) {
    assertThat(second.get("system").toString()).isEqualTo(first.get("system").toString());
    assertThat(second.get("tools").toString()).isEqualTo(first.get("tools").toString());
  }

  public static void assertMessagesExtend(JsonNode first, JsonNode second) {
    List<JsonNode> earlier = first.get("messages").valueStream().toList();
    List<JsonNode> later = second.get("messages").valueStream().toList();
    assertThat(later).hasSizeGreaterThan(earlier.size());
    assertThat(later.subList(0, earlier.size())).isEqualTo(earlier);
  }

  public static SpanData only(List<SpanData> spans, String name) {
    var matching = named(spans, name);
    assertThat(matching).hasSize(1);
    return matching.getFirst();
  }

  public static List<SpanData> named(List<SpanData> spans, String name) {
    return spans.stream()
        .filter(span -> span.getName().equals(name))
        .sorted(Comparator.comparingLong(SpanData::getStartEpochNanos))
        .toList();
  }

  public static void flush(SdkTracerProvider tracerProvider, SdkLoggerProvider loggerProvider) {
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    loggerProvider.forceFlush().join(5, TimeUnit.SECONDS);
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
}
