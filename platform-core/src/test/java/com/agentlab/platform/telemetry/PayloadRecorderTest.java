package com.agentlab.platform.telemetry;

import static com.agentlab.platform.TestUtils.onlyRecord;
import static com.agentlab.platform.run.RunFixtures.run;
import static com.agentlab.platform.run.RunFixtures.workflow;
import static com.agentlab.platform.telemetry.TelemetryFixtures.bytesOf;
import static com.agentlab.platform.telemetry.TelemetryFixtures.chat;
import static com.agentlab.platform.telemetry.TelemetryFixtures.idOf;
import static com.agentlab.platform.telemetry.TelemetryFixtures.keyValues;
import static com.agentlab.platform.telemetry.TelemetryFixtures.toolCallContext;
import static com.agentlab.platform.telemetry.TelemetryFixtures.traced;
import static com.agentlab.platform.telemetry.TelemetryFixtures.unanswered;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunContext;

import io.micrometer.observation.Observation;
import io.micrometer.tracing.handler.TracingObservationHandler;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.logs.SdkLoggerProvider;
import io.opentelemetry.sdk.logs.export.SimpleLogRecordProcessor;
import io.opentelemetry.sdk.testing.exporter.InMemoryLogRecordExporter;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;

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
  private final RunContext run = run();

  @Test
  void shouldRecordToolResultInToolSpanContextAndReferenceIt() {
    // given
    var context = traced(toolCallContext("exchange_rate", "{\"rate\":0.0851}"));
    TracingObservationHandler.TracingContext tracing =
        context.get(TracingObservationHandler.TracingContext.class);
    var span = tracing.getSpan().context();

    // when
    recorder.map(context);

    // then
    var record = onlyRecord(exporter);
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
    recorder.map(traced(chat(run, List.of(system, question), "first reply")));

    // when
    recorder.map(
        traced(chat(run, List.of(system, question, firstReply, followUp), "second reply")));

    // then
    var second = exporter.getFinishedLogRecordItems().get(1).getBodyValue().asString();
    assertThat(second)
        .contains("follow up", "second reply")
        .doesNotContain("system rules", "question one");
  }

  @ParameterizedTest
  @ValueSource(strings = {"question one", "question two"})
  void shouldRecordEveryMessageOfANewConversationInTheSameRun(String question) {
    // given
    var system = new SystemMessage("system rules");
    recorder.map(traced(chat(run, List.of(system, new UserMessage("question one")), "one")));

    // when
    recorder.map(traced(chat(run, List.of(system, new UserMessage(question)), "two")));

    // then
    assertThat(exporter.getFinishedLogRecordItems().get(1).getBodyValue().asString())
        .contains("system rules", question, "two");
  }

  @Test
  void shouldRecordTheWholePromptOfEveryWorkflowCall() {
    // given
    var workflow = workflow();
    var system = new SystemMessage("system rules");
    var question = new UserMessage("question one");
    var firstReply = new AssistantMessage("first reply");
    var problems = new UserMessage("what was wrong");
    recorder.map(traced(chat(workflow, List.of(system, question), "first reply")));

    // when
    recorder.map(
        traced(chat(workflow, List.of(system, question, firstReply, problems), "second reply")));

    // then
    assertThat(exporter.getFinishedLogRecordItems().get(1).getBodyValue().asString())
        .contains("system rules", "question one", "first reply", "what was wrong", "second reply");
  }

  @Test
  void shouldRecordTheSameWholePromptForEveryParallelVote() {
    // given
    var workflow = workflow();
    var prompt = List.<Message>of(new SystemMessage("vote rules"), new UserMessage("item one"));

    // when
    IntStream.range(0, 20)
        .parallel()
        .forEach(vote -> recorder.map(traced(chat(workflow, prompt, "in scope"))));

    // then
    assertThat(exporter.getFinishedLogRecordItems())
        .hasSize(20)
        .allSatisfy(record ->
            assertThat(record.getBodyValue().asString())
                .contains("vote rules", "item one", "in scope"));
  }

  @Test
  void shouldMaskPiiInRecordedPrompt() {
    // when
    recorder.map(traced(chat(run, List.of(new UserMessage("mail ola@example.com now")), "ok")));

    // then
    assertThat(onlyRecord(exporter).getBodyValue().asString())
        .doesNotContain("ola@example.com")
        .contains("mail ");
  }

  @Test
  void shouldMaskPiiNextToLineBreaksAndKeepBodyValidJson() {
    // when
    recorder.map(
        traced(
            chat(
                run,
                List.of(new UserMessage("card\n4111111111111111 and\nbob@example.com")),
                "ok")));

    // then
    var body = onlyRecord(exporter).getBodyValue().asString();
    assertThat(body).doesNotContain("4111111111111111", "bob@example.com");
    assertThat(JSON.readTree(body).get("messages").get(0).get("text").asString())
        .startsWith("card\n")
        .contains("\n[EMAIL]");
  }

  @Test
  void shouldRecordNothingForFailedAttemptAndKeepItsMessagesForTheCallThatAnswers() {
    // given
    var question = new UserMessage("question one");
    var failed = traced(unanswered(run, List.of(question)));
    recorder.map(failed);

    // when
    recorder.map(traced(chat(run, List.of(question), "answer")));

    // then
    assertThat(onlyRecord(exporter).getBodyValue().asString()).contains("question one", "answer");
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

  @Test
  void shouldLeaveOutTextAnAgentWithholds() {
    // given
    var question =
        UserMessage.builder()
            .text("Earlier: what people wrote. Now: and then?")
            .metadata(Map.of(PayloadRecorder.WITHHELD, "what people wrote"))
            .build();

    // when
    recorder.map(traced(chat(run, List.of(question), "reply")));

    // then
    assertThat(onlyRecord(exporter).getBodyValue().asString())
        .contains("Earlier: [not recorded]. Now: and then?")
        .doesNotContain("what people wrote");
  }

  @Test
  void shouldRecordOnlyTheNoteWhenTheWithheldTextIsNotFound() {
    // given
    var question =
        UserMessage.builder()
            .text("Earlier: what people  wrote. Now: and then?")
            .metadata(Map.of(PayloadRecorder.WITHHELD, "what people wrote"))
            .build();

    // when
    recorder.map(traced(chat(run, List.of(question), "reply")));

    // then
    assertThat(
            JSON.readTree(onlyRecord(exporter).getBodyValue().asString())
                .at("/messages/0/text")
                .asString())
        .isEqualTo("[not recorded]");
  }

  @Test
  void shouldRecordTheWholeMessageWhenNothingIsWithheld() {
    // given
    var question =
        UserMessage.builder()
            .text("and then?")
            .metadata(Map.of(PayloadRecorder.WITHHELD, ""))
            .build();

    // when
    recorder.map(traced(chat(run, List.of(question), "reply")));

    // then
    assertThat(
            JSON.readTree(onlyRecord(exporter).getBodyValue().asString())
                .at("/messages/0/text")
                .asString())
        .isEqualTo("and then?");
  }
}
