package com.agentlab.platform.telemetry;

import static com.agentlab.platform.run.RunFixtures.GOAL;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunId;

import io.micrometer.common.KeyValue;
import io.micrometer.observation.Observation;
import io.micrometer.tracing.handler.TracingObservationHandler;
import io.micrometer.tracing.test.simple.SimpleSpan;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.logs.SdkLoggerProvider;
import io.opentelemetry.sdk.logs.data.LogRecordData;
import io.opentelemetry.sdk.logs.export.SimpleLogRecordProcessor;
import io.opentelemetry.sdk.testing.exporter.InMemoryLogRecordExporter;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.observation.ChatModelObservationContext;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.tool.definition.DefaultToolDefinition;
import org.springframework.ai.tool.observation.ToolCallingObservationContext;

class PayloadRecorderTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final InMemoryLogRecordExporter exporter = InMemoryLogRecordExporter.create();
  private final PayloadRecorder recorder =
      new PayloadRecorder(
          OpenTelemetrySdk.builder()
              .setLoggerProvider(
                  SdkLoggerProvider.builder()
                      .addLogRecordProcessor(SimpleLogRecordProcessor.create(exporter))
                      .build())
              .build());
  private final RunContext run = RunContext.start(RunId.random(), RunBudget.defaults(), GOAL);

  @Test
  void shouldRecordToolResultInToolSpanContextAndReferenceIt() {
    // given
    var context = traced(toolCall("exchange_rate", "{\"rate\":0.0851}"));
    TracingObservationHandler.TracingContext tracing =
        context.get(TracingObservationHandler.TracingContext.class);
    var span = tracing.getSpan().context();

    // when
    recorder.map(context);

    // then
    var record = onlyRecord();
    assertThat(record.getSpanContext().getTraceId()).isEqualTo(span.traceId());
    assertThat(record.getSpanContext().getSpanId()).isEqualTo(span.spanId());
    assertThat(record.getBodyValue().asString())
        .contains("{\\\"rate\\\":0.0851}")
        .doesNotContain("arguments");
    assertThat(keyValues(context))
        .containsEntry(PayloadRecorder.REF, idOf(record))
        .containsEntry(PayloadRecorder.BYTES, bytesOf(record));
  }

  @Test
  void shouldRecordOnlyMessagesAddedSinceTheRunsPreviousCall() {
    // given
    var system = new SystemMessage("system rules");
    var question = new UserMessage("question one");
    var firstReply = new AssistantMessage("first reply");
    var followUp = new UserMessage("follow up");
    recorder.map(traced(chat(List.of(system, question), "first reply")));

    // when
    recorder.map(traced(chat(List.of(system, question, firstReply, followUp), "second reply")));

    // then
    var second = exporter.getFinishedLogRecordItems().get(1).getBodyValue().asString();
    assertThat(second)
        .contains("follow up", "second reply")
        .doesNotContain("system rules", "question one");
  }

  @Test
  void shouldMaskPiiInRecordedPrompt() {
    // when
    recorder.map(traced(chat(List.of(new UserMessage("mail ola@example.com now")), "ok")));

    // then
    assertThat(onlyRecord().getBodyValue().asString())
        .doesNotContain("ola@example.com")
        .contains("mail ");
  }

  @Test
  void shouldMaskPiiNextToLineBreaksAndKeepBodyValidJson() {
    // when
    recorder.map(
        traced(
            chat(List.of(new UserMessage("card\n4111111111111111 and\nbob@example.com")), "ok")));

    // then
    var body = onlyRecord().getBodyValue().asString();
    assertThat(body).doesNotContain("4111111111111111", "bob@example.com");
    assertThat(JSON.readTree(body).get("messages").get(0).get("text").asString())
        .startsWith("card\n")
        .contains("\n[EMAIL]");
  }

  @Test
  void shouldRecordNothingForFailedAttemptAndKeepItsMessagesForTheCallThatAnswers() {
    // given
    var question = new UserMessage("question one");
    var failed = traced(unanswered(List.of(question)));
    recorder.map(failed);

    // when
    recorder.map(traced(chat(List.of(question), "answer")));

    // then
    assertThat(onlyRecord().getBodyValue().asString()).contains("question one", "answer");
    assertThat(failed.getAllKeyValues()).isEmpty();
  }

  @Test
  void shouldLeaveOtherObservationsUntouched() {
    // given
    var context = new Observation.Context();

    // when
    recorder.map(context);

    // then
    assertThat(exporter.getFinishedLogRecordItems()).isEmpty();
    assertThat(context.getAllKeyValues()).isEmpty();
  }

  private <T extends Observation.Context> T traced(T context) {
    var span = new SimpleSpan();
    span.context().setTraceId("4bf92f3577b34da6a3ce929d0e0e4736");
    span.context().setSpanId("00f067aa0ba902b7");
    span.context().setSampled(true);
    var tracing = new TracingObservationHandler.TracingContext();
    tracing.setSpan(span);
    context.put(TracingObservationHandler.TracingContext.class, tracing);
    return context;
  }

  private ChatModelObservationContext chat(List<Message> messages, String reply) {
    var context = unanswered(messages);
    context.setResponse(new ChatResponse(List.of(new Generation(new AssistantMessage(reply)))));
    return context;
  }

  private ChatModelObservationContext unanswered(List<Message> messages) {
    var prompt =
        new Prompt(
            messages,
            ToolCallingChatOptions.builder()
                .model("claude-opus-5-5")
                .toolContext(Map.of(RunContext.KEY, run))
                .build());
    return ChatModelObservationContext.builder().prompt(prompt).provider("anthropic").build();
  }

  private static ToolCallingObservationContext toolCall(String tool, String result) {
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

  private LogRecordData onlyRecord() {
    assertThat(exporter.getFinishedLogRecordItems()).hasSize(1);
    return exporter.getFinishedLogRecordItems().getFirst();
  }

  private static String idOf(LogRecordData record) {
    return record.getAttributes().get(AttributeKey.stringKey(PayloadRecorder.ID));
  }

  private static String bytesOf(LogRecordData record) {
    return Integer.toString(
        record.getBodyValue().asString().getBytes(StandardCharsets.UTF_8).length);
  }

  private static Map<String, String> keyValues(Observation.Context context) {
    return context.getAllKeyValues().stream()
        .collect(Collectors.toMap(KeyValue::getKey, KeyValue::getValue));
  }
}
