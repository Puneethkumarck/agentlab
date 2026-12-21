package com.agentlab.repodesk;

import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.PARENT;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.questionInThread;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.threadMessage;
import static io.opentelemetry.api.common.AttributeKey.stringKey;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.repodesk.test.typesafe.JevStubs;

import io.opentelemetry.sdk.logs.SdkLoggerProvider;
import io.opentelemetry.sdk.testing.exporter.InMemoryLogRecordExporter;
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.data.SpanData;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

@ExtendWith(OutputCaptureExtension.class)
@Import(ScreeningPrivacyBusinessTest.Exporters.class)
@TestPropertySource(properties = "logging.level.root=debug")
class ScreeningPrivacyBusinessTest extends SlackBusinessTest {

  private static final String[] WRITTEN = {"Questionword", "Threadword", "U0ANNA001", "U0BEN0002"};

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

  static Stream<Arguments> endings() {
    return Stream.of(
        arguments(
            named("decided", (Consumer<JevStubs>) jev -> jev.decides("ignore")),
            "ignore",
            "0.000021"),
        arguments(
            named(
                "refused, repeating the text",
                (Consumer<JevStubs>) jev -> jev.refusesRepeating("Questionword Threadword")),
            "none",
            null));
  }

  @BeforeEach
  void clearExporters() {
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    spans.reset();
    loggerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    records.reset();
  }

  @ParameterizedTest
  @MethodSource("endings")
  void shouldTraceTheDecisionAndItsCostAndKeepTheTextOutOfTracesAndLogs(
      Consumer<JevStubs> ending, String decision, String cost, CapturedOutput output) {
    // given
    ending.accept(jev);
    slack.putThread(PARENT, List.of(threadMessage(PARENT, "U0ANNA001", "Threadword")));
    slack.send(questionInThread(MESSAGE, PARENT, "U0BEN0002", "Questionword?"));

    // when
    awaitScreened(1);

    // then
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    loggerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    var finished = spans.getFinishedSpanItems();
    assertThat(finished)
        .filteredOn(span -> span.getName().equals("repodesk screening"))
        .singleElement()
        .satisfies(screening -> {
          var attributes = screening.getAttributes();
          assertThat(attributes.get(stringKey("agentlab.screening.decision"))).isEqualTo(decision);
          assertThat(attributes.get(stringKey("agentlab.screening.cost_usd"))).isEqualTo(cost);
          assertThat(attributes.get(stringKey("gen_ai.request.model"))).isEqualTo("jev-1.16.0");
          assertThat(finished)
              .filteredOn(span -> span.getParentSpanId().equals(screening.getSpanId()))
              .extracting(SpanData::getName)
              .containsExactly("decision jev-1.16.0");
        });
    assertThat(finished).allSatisfy(span -> assertThat(span.toString()).doesNotContain(WRITTEN));
    assertThat(records.getFinishedLogRecordItems())
        .allSatisfy(record -> assertThat(record.toString()).doesNotContain(WRITTEN));
    assertThat(output.getAll())
        .contains("systemone")
        .doesNotContain(WRITTEN)
        .doesNotContain(JevStubs.API_KEY);
  }
}
