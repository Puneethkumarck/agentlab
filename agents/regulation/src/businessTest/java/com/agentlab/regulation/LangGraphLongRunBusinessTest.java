package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.TEST_CITED;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.answered;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.ended;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;

import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.data.SpanData;

import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

@Import(LangGraphLongRunBusinessTest.Exporters.class)
@TestPropertySource(
    properties = {
      "regulation.variant=langgraph",
      "regulation.run.max-steps=30",
      "regulation.run.token-budget=1000000"
    })
class LangGraphLongRunBusinessTest extends BusinessTest {

  @TestConfiguration
  static class Exporters {
    @Bean
    InMemorySpanExporter inMemorySpanExporter() {
      return InMemorySpanExporter.create();
    }
  }

  @Autowired private InMemorySpanExporter spans;
  @Autowired private SdkTracerProvider tracerProvider;

  LangGraphLongRunBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @BeforeEach
  void clearSpans() {
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    spans.reset();
  }

  @Test
  void shouldAnswerInTheLastStepOfALongRun() {
    // given
    var lookups =
        IntStream.range(0, 29)
            .mapToObj(
                turn -> read("toolu_" + turn, turn % 2 == 0 ? "lantern:1" : "lantern:3(1)(a)"));
    anthropic.stubConversation(
        Stream.concat(lookups, Stream.of(claims("toolu_last", "lantern:3(1)(a)")))
            .toArray(String[]::new));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response).isEqualTo(answered(response.runId(), TEST_CITED));
    assertThat(anthropic.messageRequests()).hasSize(30);
  }

  @Test
  void shouldEndALongRunAtItsOwnLimit() {
    // given
    anthropic.stubConversation(
        IntStream.range(0, 31)
            .mapToObj(turn -> read("toolu_" + turn, turn % 2 == 0 ? "lantern:1" : "lantern:2"))
            .toArray(String[]::new));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response).isEqualTo(ended(response.runId(), RunOutcome.STEP_LIMIT, "AGL-REG-0006"));
    assertThat(anthropic.messageRequests()).hasSize(30);
  }

  @Test
  void shouldTraceEveryStepUnderTheRun() {
    // given
    anthropic.stubConversation(
        read("toolu_1", "lantern:3(1)(a)"), claims("toolu_2", "lantern:3(1)(a)"));

    // when
    ask(QUESTION);

    // then
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    var finished = spans.getFinishedSpanItems();
    var run =
        finished.stream()
            .filter(span -> span.getName().equals("regulation run"))
            .findFirst()
            .orElseThrow();
    assertThat(finished)
        .extracting(SpanData::getName)
        .contains("chat claude-opus-5-5", "execute_tool read_provision");
    assertThat(finished).extracting(SpanData::getTraceId).containsOnly(run.getTraceId());
    assertThat(finished)
        .filteredOn(span -> !span.getName().equals("regulation run"))
        .extracting(SpanData::getParentSpanId)
        .contains(run.getSpanId());
  }
}
