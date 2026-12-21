package com.agentlab.repodesk;

import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.answers;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.answersAs;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.findsNothing;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.readsFile;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.OTHER_MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.PARENT;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.threadMessage;
import static io.opentelemetry.api.common.AttributeKey.stringKey;
import static org.assertj.core.api.Assertions.assertThat;

import io.opentelemetry.sdk.logs.SdkLoggerProvider;
import io.opentelemetry.sdk.testing.exporter.InMemoryLogRecordExporter;
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.data.SpanData;

import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

@Import(AnswerTraceBusinessTest.Exporters.class)
class AnswerTraceBusinessTest extends SlackBusinessTest {

  @TestConfiguration
  static class Exporters {
    @Bean
    InMemorySpanExporter inMemorySpanExporter() {
      return InMemorySpanExporter.create();
    }

    @Bean
    InMemoryLogRecordExporter inMemoryLogRecordExporter() {
      return InMemoryLogRecordExporter.create();
    }
  }

  @Autowired private InMemorySpanExporter spans;
  @Autowired private SdkTracerProvider tracerProvider;
  @Autowired private InMemoryLogRecordExporter records;
  @Autowired private SdkLoggerProvider loggerProvider;

  @BeforeEach
  void clearSpans() {
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    spans.reset();
    loggerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    records.reset();
  }

  @Test
  void shouldTraceOneRunWithItsCostStepsAndSourcesAndNoText() {
    // given
    anthropic.stubConversation(
        readsFile("README.md"),
        readsFile("docs/adr/0001-refunds-by-hand.md"),
        answers("By a person.", "Every refund is approved.", 2));

    // when
    var reply = replyTo("Who approves refunds?");

    // then
    assertThat(reply).startsWith("By a person.");
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    var finished = spans.getFinishedSpanItems();
    assertThat(finished)
        .extracting(SpanData::getTraceId)
        .hasSizeGreaterThan(5)
        .containsOnly(finished.getFirst().getTraceId());
    assertThat(finished)
        .extracting(SpanData::getName)
        .contains("execute_tool github_get_file_contents", "chat claude-opus-5-5");
    assertThat(finished)
        .filteredOn(span -> span.getName().equals("repodesk run"))
        .singleElement()
        .satisfies(run -> {
          var attributes = run.getAttributes();
          assertThat(attributes.get(stringKey("agentlab.run.outcome"))).isEqualTo("ANSWERED");
          assertThat(attributes.get(stringKey("agentlab.run.steps"))).isEqualTo("3");
          assertThat(attributes.get(stringKey("agentlab.run.cost_usd"))).isEqualTo("0.0024");
          assertThat(attributes.get(stringKey("agentlab.run.sources")))
              .isEqualTo("README.md,docs/adr/0001-refunds-by-hand.md");
        });
    assertThat(finished)
        .allSatisfy(span ->
            assertThat(span.getAttributes().toString())
                .doesNotContain("approves refunds", "By a person"));
  }

  @ParameterizedTest
  @CsvSource({
    "status, Is the refund form done?, Not yet., The form is planned.",
    "problem, Why are refunds slow?, A person checks each one., The effect is a wait.",
    "code, Where is the refund rule?, In the docs., The file is `README.md`.",
    "explanation, How do refunds work?, A person approves them., The shop then pays."
  })
  void shouldPostAnAnswerOfEachKindAndTraceItsKind(
      String kind, String question, String plain, String details) {
    // given
    anthropic.stubConversation(readsFile("README.md"), answersAs(kind, plain, details, 1));

    // when
    var reply = replyTo(question);

    // then
    assertThat(reply).startsWith(plain + "\n\n" + details + "\n\n*Sources*").contains("README.md");
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    assertThat(spans.getFinishedSpanItems())
        .filteredOn(span -> span.getName().equals("repodesk run"))
        .extracting(span -> span.getAttributes().get(stringKey("agentlab.run.answer_kind")))
        .containsExactly(kind);
  }

  @Test
  void shouldTraceNoKindWithoutAnAnswer() {
    // when
    var reply = replyTo("When is it planned?");

    // then
    assertThat(reply).isEqualTo(REPLY);
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    assertThat(spans.getFinishedSpanItems())
        .filteredOn(span -> span.getName().equals("repodesk run"))
        .extracting(span -> span.getAttributes().get(stringKey("agentlab.run.answer_kind")))
        .containsOnlyNulls();
  }

  @Test
  void shouldTraceEachQuestionOfAThreadOnItsOwnAndNoneOfItsText() {
    // given
    slack.putThread(PARENT, List.of(threadMessage(PARENT, "U0ANNA001", "The earlier words")));
    var first = replyInThread(MESSAGE, "U0ANNA001", "and now?");

    // when
    var second = replyInThread(OTHER_MESSAGE, "U0BEN0002", "and then?");

    // then
    assertThat(List.of(first, second)).containsExactly(REPLY, REPLY);
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    var finished = spans.getFinishedSpanItems();
    assertThat(finished)
        .filteredOn(span -> span.getName().equals("repodesk run"))
        .extracting(SpanData::getTraceId)
        .hasSize(2)
        .doesNotHaveDuplicates();
    assertThat(finished)
        .allSatisfy(span ->
            assertThat(span.getAttributes().toString())
                .doesNotContain("The earlier words", "U0ANNA001"));
    loggerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    assertThat(records.getFinishedLogRecordItems())
        .extracting(record -> record.getBodyValue().asString())
        .filteredOn(body -> body.contains("<question>"))
        .hasSize(2)
        .allSatisfy(body ->
            assertThat(body)
                .contains("[not recorded]", "Now person ")
                .doesNotContain("The earlier words", "U0ANNA001"));
  }

  @Test
  void shouldKeepTheQuestionAndTheToolResultsMaskedInTheHistory() {
    // given
    gitHub.addFile("docs/plans.md", "Sourceword by jane.doe+news@example.co.uk");
    anthropic.stubConversation(readsFile("docs/plans.md"), findsNothing("the date"));

    // when
    var reply = replyTo("When is it planned?");

    // then
    assertThat(reply).isEqualTo("I could not find this in acme/shop: the date");
    loggerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    assertThat(records.getFinishedLogRecordItems())
        .extracting(record -> record.getBodyValue().asString())
        .anyMatch(body -> body.contains("When is it planned?"))
        .anyMatch(body -> body.contains("Sourceword by [EMAIL]"))
        .noneMatch(body -> body.contains("jane.doe"));
  }
}
