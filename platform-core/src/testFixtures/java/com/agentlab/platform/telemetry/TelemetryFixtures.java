package com.agentlab.platform.telemetry;

import static lombok.AccessLevel.PRIVATE;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.audit.GuardVerdict;
import com.agentlab.platform.run.RunContext;

import io.micrometer.common.KeyValue;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationHandler;
import io.micrometer.tracing.handler.TracingObservationHandler;
import io.micrometer.tracing.test.simple.SimpleSpan;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.sdk.logs.data.LogRecordData;
import io.opentelemetry.sdk.testing.exporter.InMemoryLogRecordExporter;
import lombok.NoArgsConstructor;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.observation.ChatModelObservationContext;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.tool.definition.DefaultToolDefinition;
import org.springframework.ai.tool.observation.ToolCallingObservationContext;

@NoArgsConstructor(access = PRIVATE)
public final class TelemetryFixtures {

  public static Map<String, String> keyValues(Observation.Context context) {
    return context.getAllKeyValues().stream()
        .collect(Collectors.toMap(KeyValue::getKey, KeyValue::getValue));
  }

  public static <T extends Observation.Context> T traced(T context) {
    var span = new SimpleSpan();
    span.context().setTraceId("4bf92f3577b34da6a3ce929d0e0e4736");
    span.context().setSpanId("00f067aa0ba902b7");
    span.context().setSampled(true);
    var tracing = new TracingObservationHandler.TracingContext();
    tracing.setSpan(span);
    context.put(TracingObservationHandler.TracingContext.class, tracing);
    return context;
  }

  public static ChatModelObservationContext chat(
      RunContext run, List<Message> messages, String reply) {
    var context = unanswered(run, messages);
    context.setResponse(new ChatResponse(List.of(new Generation(new AssistantMessage(reply)))));
    return context;
  }

  public static ChatModelObservationContext unanswered(RunContext run, List<Message> messages) {
    var prompt =
        new Prompt(
            messages,
            ToolCallingChatOptions.builder()
                .model("claude-opus-5-5")
                .toolContext(Map.of(RunContext.KEY, run))
                .build());
    return ChatModelObservationContext.builder().prompt(prompt).provider("anthropic").build();
  }

  public static ToolCallingObservationContext toolCallContext(String tool, String result) {
    var context =
        ToolCallingObservationContext.builder()
            .toolDefinition(
                DefaultToolDefinition.builder()
                    .name(tool)
                    .description("d")
                    .inputSchema("{}")
                    .build())
            .toolCallArguments("{}")
            .build();
    context.setToolCallResult(result);
    return context;
  }

  public static LogRecordData onlyRecord(InMemoryLogRecordExporter exporter) {
    assertThat(exporter.getFinishedLogRecordItems()).hasSize(1);
    return exporter.getFinishedLogRecordItems().getFirst();
  }

  public static String idOf(LogRecordData record) {
    return record.getAttributes().get(AttributeKey.stringKey(PayloadRecorder.ID));
  }

  public static String bytesOf(LogRecordData record) {
    return Integer.toString(
        record.getBodyValue().asString().getBytes(StandardCharsets.UTF_8).length);
  }

  public static double toolCalls(MeterRegistry meters, String tool, String result) {
    return meters
        .counter("agentlab.tool.calls", "agent", "research", "tool", tool, "result", result)
        .count();
  }

  public static double guardTrips(MeterRegistry meters, GuardVerdict verdict) {
    return meters
        .counter(
            "agentlab.guard.trips",
            "agent",
            "research",
            "guard",
            "pii",
            "stage",
            "INPUT",
            "verdict",
            verdict.name())
        .count();
  }

  public record Capturing(List<Observation.Context> stopped)
      implements ObservationHandler<Observation.Context> {

    @Override
    public void onStop(Observation.Context context) {
      stopped.add(context);
    }

    @Override
    public boolean supportsContext(Observation.Context context) {
      return true;
    }
  }
}
