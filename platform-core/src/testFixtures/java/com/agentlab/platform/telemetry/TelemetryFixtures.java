package com.agentlab.platform.telemetry;

import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.audit.GuardStage;
import com.agentlab.platform.audit.GuardVerdict;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.stage.StageCaller;

import io.micrometer.common.KeyValue;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationHandler;
import io.micrometer.tracing.handler.TracingObservationHandler;
import io.micrometer.tracing.test.simple.SimpleSpan;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.sdk.logs.data.LogRecordData;
import lombok.NoArgsConstructor;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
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
    context.setResponse(text(reply));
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

  public static ChatModelObservationContext answeredStageCall(String model) {
    var options =
        ToolCallingChatOptions.builder()
            .model(model)
            .toolContext(Map.of(StageCaller.STAGE_KEY, "group"))
            .build();
    var context =
        ChatModelObservationContext.builder()
            .prompt(new Prompt("hello", options))
            .provider("anthropic")
            .build();
    context.setResponse(
        new ChatResponse(
            List.of(new Generation(new AssistantMessage("done"))),
            ChatResponseMetadata.builder().usage(new DefaultUsage(100, 50)).build()));
    return context;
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

  public static String idOf(LogRecordData record) {
    return record.getAttributes().get(AttributeKey.stringKey(PayloadRecorder.ID));
  }

  public static String bytesOf(LogRecordData record) {
    return Integer.toString(
        record.getBodyValue().asString().getBytes(StandardCharsets.UTF_8).length);
  }

  public static double toolCalls(MeterRegistry meters, String agent, String tool, String result) {
    return meters
        .counter("agentlab.tool.calls", "agent", agent, "tool", tool, "result", result)
        .count();
  }

  public static double guardTrips(
      MeterRegistry meters, String agent, String guard, GuardStage stage, GuardVerdict verdict) {
    return meters
        .counter(
            "agentlab.guard.trips",
            "agent",
            agent,
            "guard",
            guard,
            "stage",
            stage.name(),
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
