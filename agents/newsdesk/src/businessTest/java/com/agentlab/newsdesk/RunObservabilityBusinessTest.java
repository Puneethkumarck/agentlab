package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.TestUtils.attribute;
import static com.agentlab.newsdesk.test.TestUtils.only;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.reply;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storiesCiting;
import static com.agentlab.platform.TestUtils.onlyJson;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.telemetry.RunTelemetry;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import io.opentelemetry.sdk.trace.SdkTracerProvider;

import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

@Import(RunObservabilityBusinessTest.Exporters.class)
class RunObservabilityBusinessTest extends BusinessTest {

  private static final String PROMPTS =
      "baseline-system@v1,relevance-rule@v1,ranking-rule@v1,news-day@v1,news-item@v1";

  @TestConfiguration
  static class Exporters {
    @Bean
    InMemorySpanExporter inMemorySpanExporter() {
      return InMemorySpanExporter.create();
    }
  }

  @Autowired private InMemorySpanExporter spans;
  @Autowired private SdkTracerProvider tracerProvider;

  private final Logger runLogger = (Logger) LoggerFactory.getLogger(RunTelemetry.LOGGER);
  private final ListAppender<ILoggingEvent> summaries = new ListAppender<>();

  RunObservabilityBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @BeforeEach
  void capture() {
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    spans.reset();
    summaries.start();
    runLogger.addAppender(summaries);
  }

  @AfterEach
  void release() {
    runLogger.detachAppender(summaries);
  }

  @Test
  void shouldTraceAnAnsweredRunByVariantAndStage() {
    // given
    anthropic.stubConversation(endTurn(reply(0, storiesCiting(1, 1))));

    // when
    var response = digestOf("2026-02-10");

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.ANSWERED);
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    var run = only(spans.getFinishedSpanItems(), "newsdesk run");
    assertThat(attribute(run, "agentlab.run.variant")).isEqualTo("baseline");
    assertThat(attribute(run, "agentlab.run.outcome")).isEqualTo("ANSWERED");
    assertThat(attribute(run, "agentlab.run.prompts")).isEqualTo(PROMPTS);
    assertThat(attribute(run, "agentlab.run.cost_usd")).isNotBlank();
    var chat = only(spans.getFinishedSpanItems(), "chat " + PRIMARY);
    assertThat(chat.getTraceId()).isEqualTo(run.getTraceId());
    assertThat(attribute(chat, "agentlab.stage")).isEqualTo("digest");
    assertThat(attribute(chat, "gen_ai.usage.input_tokens")).isEqualTo("100");
    var summary = onlyJson(summaries);
    assertThat(summary.get("variant").asString()).isEqualTo("baseline");
    assertThat(summary.get("costUsd").decimalValue()).isPositive();
  }

  @Test
  void shouldTraceARunThatNeverCallsTheModel() {
    // when
    digestOf("2026-02-03");

    // then
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    var run = only(spans.getFinishedSpanItems(), "newsdesk run");
    assertThat(attribute(run, "agentlab.run.outcome")).isEqualTo("NOT_FOUND");
    assertThat(onlyJson(summaries).get("steps").asInt()).isZero();
  }
}
