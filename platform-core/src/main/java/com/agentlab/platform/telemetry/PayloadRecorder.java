package com.agentlab.platform.telemetry;

import com.agentlab.platform.advisor.RunBudgetAdvisor;
import com.agentlab.platform.masking.PiiMasker;

import io.micrometer.common.KeyValue;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationFilter;
import io.micrometer.tracing.handler.TracingObservationHandler;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.logs.Logger;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.TraceFlags;
import io.opentelemetry.api.trace.TraceState;
import io.opentelemetry.context.Context;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.observation.ChatModelObservationContext;
import org.springframework.ai.tool.observation.ToolCallingObservationContext;

public class PayloadRecorder implements ObservationFilter {

  public static final String REF = "agentlab.payload.ref";
  public static final String BYTES = "agentlab.payload.bytes";
  public static final String ID = "agentlab.payload.id";
  public static final String SCOPE = "agentlab.payload";

  public static final String WITHHELD = "agentlab.payload.withheld";

  private static final String NOT_RECORDED = "[not recorded]";
  private static final AttributeKey<String> ID_KEY = AttributeKey.stringKey(ID);
  private static final AttributeKey<String> KIND_KEY =
      AttributeKey.stringKey("agentlab.payload.kind");
  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final Logger logger;

  public PayloadRecorder(OpenTelemetry openTelemetry) {
    this.logger = openTelemetry.getLogsBridge().get(SCOPE);
  }

  @Override
  public Observation.Context map(Observation.Context context) {
    switch (context) {
      case ChatModelObservationContext chat when chat.getResponse() != null ->
          record(chat, "chat", chatPayload(chat));
      case ToolCallingObservationContext tool -> record(tool, "tool", toolPayload(tool));
      default -> {}
    }
    return context;
  }

  private void record(Observation.Context context, String kind, Map<String, Object> payload) {
    var body = JSON.writeValueAsString(payload);
    var id = UUID.randomUUID().toString();
    var record =
        logger
            .logRecordBuilder()
            .setBody(body)
            .setAttribute(ID_KEY, id)
            .setAttribute(KIND_KEY, kind);
    spanContext(context).ifPresent(span -> record.setContext(Context.root().with(Span.wrap(span))));
    record.emit();
    context.addHighCardinalityKeyValue(KeyValue.of(REF, id));
    context.addHighCardinalityKeyValue(
        KeyValue.of(BYTES, Integer.toString(body.getBytes(StandardCharsets.UTF_8).length)));
  }

  private static Map<String, Object> chatPayload(ChatModelObservationContext chat) {
    var prompt = chat.getRequest();
    var messages = prompt.getInstructions();
    var first =
        RunBudgetAdvisor.runOf(prompt).map(run -> run.firstUnrecordedMessage(messages)).orElse(0);
    var payload = new LinkedHashMap<String, Object>();
    payload.put(
        "messages",
        messages.subList(first, messages.size()).stream().map(PayloadRecorder::message).toList());
    payload.put("reply", reply(chat.getResponse()));
    return payload;
  }

  private static Map<String, Object> toolPayload(ToolCallingObservationContext tool) {
    var payload = new LinkedHashMap<String, Object>();
    payload.put("tool", tool.getToolDefinition().name());
    payload.put("result", masked(tool.getToolCallResult()));
    return payload;
  }

  private static Map<String, Object> message(Message message) {
    var entry = new LinkedHashMap<String, Object>();
    entry.put("role", message.getMessageType().getValue());
    entry.put("text", masked(recordable(message)));
    switch (message) {
      case AssistantMessage assistant when assistant.hasToolCalls() ->
          entry.put(
              "toolCalls",
              assistant.getToolCalls().stream()
                  .map(call ->
                      Map.of(
                          "id",
                          call.id(),
                          "name",
                          call.name(),
                          "arguments",
                          masked(call.arguments())))
                  .toList());
      case ToolResponseMessage tools ->
          entry.put(
              "toolResponses",
              tools.getResponses().stream()
                  .map(response ->
                      Map.of(
                          "id", response.id(),
                          "name", response.name(),
                          "result", masked(response.responseData())))
                  .toList());
      default -> {}
    }
    return entry;
  }

  private static @Nullable String recordable(Message message) {
    var text = message.getText();
    if (text == null
        || !(message.getMetadata().get(WITHHELD) instanceof String withheld)
        || withheld.isEmpty()) {
      return text;
    }
    return text.contains(withheld) ? text.replace(withheld, NOT_RECORDED) : NOT_RECORDED;
  }

  private static List<Map<String, Object>> reply(@Nullable ChatResponse response) {
    return response == null
        ? List.of()
        : response.getResults().stream().map(result -> message(result.getOutput())).toList();
  }

  private static String masked(@Nullable String text) {
    return text == null ? "" : PiiMasker.mask(text);
  }

  private static Optional<SpanContext> spanContext(Observation.Context context) {
    TracingObservationHandler.@Nullable TracingContext tracing =
        context.get(TracingObservationHandler.TracingContext.class);
    if (tracing == null || tracing.getSpan() == null) {
      return Optional.empty();
    }
    var span = tracing.getSpan().context();
    return Optional.of(
        SpanContext.create(
            span.traceId(),
            span.spanId(),
            Boolean.TRUE.equals(span.sampled()) ? TraceFlags.getSampled() : TraceFlags.getDefault(),
            TraceState.getDefault()));
  }
}
