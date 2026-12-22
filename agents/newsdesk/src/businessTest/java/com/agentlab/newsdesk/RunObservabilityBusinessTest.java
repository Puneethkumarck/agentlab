package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.TestUtils.ancestors;
import static com.agentlab.newsdesk.test.TestUtils.attribute;
import static com.agentlab.newsdesk.test.TestUtils.only;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.grouped;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.reply;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.review;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.selected;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storiesCiting;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyWith;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.written;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.writtenStory;
import static com.agentlab.newsdesk.test.fixtures.VoteRecordings.unanimous;
import static com.agentlab.newsdesk.test.fixtures.VoteRecordings.votes;
import static com.agentlab.platform.TestUtils.onlyJson;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.withUsage;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.agentlab.newsdesk.domain.digest.Category;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.telemetry.RunTelemetry;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.data.SpanData;

import java.math.BigDecimal;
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
      "baseline-system@v2,relevance-rule@v4,ranking-rule@v2,news-day@v1,news-item@v1";

  @TestConfiguration
  static class Exporters {
    @Bean
    InMemorySpanExporter inMemorySpanExporter() {
      return InMemorySpanExporter.create();
    }
  }

  @Autowired private InMemorySpanExporter spans;
  @Autowired private SdkTracerProvider tracerProvider;
  @Autowired private MeterRegistry meters;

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
    var response = baselineOf("2026-02-10");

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
    assertThat(attribute(chat, "agentlab.call.cost_usd"))
        .isEqualTo(attribute(run, "agentlab.run.cost_usd"));
    var summary = onlyJson(summaries);
    assertThat(summary.get("variant").asString()).isEqualTo("baseline");
    assertThat(summary.get("costUsd").decimalValue()).isPositive();
  }

  @Test
  void shouldTraceEachStageOfAChainWithItsTokensAndCost() {
    // given
    anthropic.stubConversation(
        withUsage(endTurn(selected(3)), 1_000, 100),
        withUsage(endTurn(grouped(storyWith(3))), 500, 50),
        withUsage(endTurn(written(1)), 2_000, 200));

    // when
    digestOf("2026-02-10");

    // then
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    assertThat(spans.getFinishedSpanItems())
        .filteredOn(span -> span.getName().equals("chat " + PRIMARY))
        .extracting(
            chat -> attribute(chat, "agentlab.stage"),
            chat -> attribute(chat, "gen_ai.usage.input_tokens"),
            chat -> attribute(chat, "gen_ai.usage.output_tokens"),
            chat -> attribute(chat, "agentlab.call.cost_usd"))
        .containsExactly(
            tuple("select", "1000", "100", "0.006"),
            tuple("group", "500", "50", "0.003"),
            tuple("write", "2000", "200", "0.012"));
    var run = only(spans.getFinishedSpanItems(), "newsdesk run");
    assertThat(attribute(run, "agentlab.run.variant")).isEqualTo("chain");
    assertThat(new BigDecimal(attribute(run, "agentlab.run.cost_usd")))
        .isEqualByComparingTo("0.021");
  }

  @Test
  void shouldTraceEachWriterOfARoute() {
    // given
    anthropic.stubConversation(
        withUsage(endTurn(selected(3, 9)), 1_000, 100),
        withUsage(
            endTurn(grouped(storyOf(Category.MARKET, 3), storyOf(Category.BUSINESS, 9))), 500, 50),
        withUsage(endTurn(writtenStory()), 2_000, 200),
        withUsage(endTurn(writtenStory()), 2_000, 200));

    // when
    routeOf("2026-02-10");

    // then
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    assertThat(spans.getFinishedSpanItems())
        .filteredOn(span -> span.getName().equals("chat " + PRIMARY))
        .extracting(
            chat -> attribute(chat, "agentlab.stage"),
            chat -> attribute(chat, "agentlab.call.cost_usd"))
        .containsExactly(
            tuple("select", "0.006"),
            tuple("group", "0.003"),
            tuple("write-market", "0.012"),
            tuple("write-business", "0.012"));
    var run = only(spans.getFinishedSpanItems(), "newsdesk run");
    assertThat(attribute(run, "agentlab.run.variant")).isEqualTo("route");
  }

  @Test
  void shouldTraceEveryVoteInTheTraceOfItsRun() {
    // given
    anthropic.replay(unanimous(4).recording());

    // when
    parallelOf("2026-02-13");

    // then
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    var run = only(spans.getFinishedSpanItems(), "newsdesk run");
    assertThat(attribute(run, "agentlab.run.variant")).isEqualTo("parallel");
    assertThat(attribute(run, "agentlab.run.steps")).isEqualTo("12");
    assertThat(spans.getFinishedSpanItems())
        .filteredOn(span -> span.getName().equals("chat " + PRIMARY))
        .hasSize(12)
        .allSatisfy(chat -> {
          assertThat(chat.getTraceId()).isEqualTo(run.getTraceId());
          assertThat(attribute(chat, "agentlab.stage")).isEqualTo("vote");
        });
  }

  @Test
  void shouldTraceEachWorkerAsAChildOfItsRunAndCountOneRun() {
    // given
    anthropic.replay(
        votes()
            .stage(
                "plan",
                "items=1,2,3,4",
                withUsage(endTurn(grouped(storyWith(2), storyWith(4))), 1_000, 100))
            .stage("write-story", "stories=1", withUsage(endTurn(writtenStory()), 2_000, 200))
            .stage("write-story", "stories=2", withUsage(endTurn(writtenStory()), 2_000, 200))
            .recording());

    // when
    orchestratorOf("2026-02-13");

    // then
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    var run = only(spans.getFinishedSpanItems(), "newsdesk run");
    assertThat(attribute(run, "agentlab.run.variant")).isEqualTo("orchestrator-workers");
    assertThat(attribute(run, "agentlab.run.steps")).isEqualTo("3");
    assertThat(new BigDecimal(attribute(run, "agentlab.run.cost_usd")))
        .isEqualByComparingTo("0.03");
    assertThat(onlyJson(summaries).get("steps").asInt()).isEqualTo(3);
    var workers =
        spans.getFinishedSpanItems().stream()
            .filter(span -> span.getName().equals("newsdesk child run"))
            .toList();
    assertThat(workers)
        .hasSize(2)
        .allSatisfy(worker -> {
          assertThat(worker.getParentSpanId()).isEqualTo(run.getSpanId());
          assertThat(attribute(worker, "agentlab.run.parent_id"))
              .isEqualTo(attribute(run, "agentlab.run.id"));
          assertThat(attribute(worker, "agentlab.run.outcome")).isEqualTo("ANSWERED");
          assertThat(attribute(worker, "agentlab.run.cost_usd")).isEqualTo("0.012");
        });
    var finished = spans.getFinishedSpanItems();
    assertThat(workers)
        .allSatisfy(worker ->
            assertThat(finished)
                .filteredOn(span -> "write-story".equals(attribute(span, "agentlab.stage")))
                .filteredOn(call -> ancestors(finished, call).contains(worker.getSpanId()))
                .hasSize(1));
  }

  @Test
  void shouldEndTheSpanOfAWorkerThatMetAnOutageWithAnError() {
    // given
    var plan = endTurn(grouped(storyWith(2)));

    // when
    outageAfter("{\"date\":\"2026-02-13\",\"variant\":\"orchestrator-workers\"}", plan);

    // then
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    var worker = only(spans.getFinishedSpanItems(), "newsdesk child run");
    assertThat(attribute(worker, "agentlab.run.outcome")).isEqualTo("error");
    assertThat(worker.getStatus().getStatusCode()).isEqualTo(StatusCode.ERROR);
  }

  @Test
  void shouldTraceARunThatNeverCallsTheModel() {
    // when
    baselineOf("2026-02-03");

    // then
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    var run = only(spans.getFinishedSpanItems(), "newsdesk run");
    assertThat(attribute(run, "agentlab.run.outcome")).isEqualTo("NOT_FOUND");
    assertThat(onlyJson(summaries).get("steps").asInt()).isZero();
  }

  @Test
  void shouldNameTheEarlierRunAndCountOnlyItsOwnCalls() {
    // given
    var earlier = outageAfterTheFirstStage();
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    spans.reset();
    anthropic.stubConversation(
        withUsage(endTurn(grouped(storyWith(3))), 500, 50),
        withUsage(endTurn(written(1)), 2_000, 200));

    // when
    digestOf("2026-02-10");

    // then
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    var run = only(spans.getFinishedSpanItems(), "newsdesk run");
    assertThat(attribute(run, "agentlab.run.resumed_from")).isEqualTo(earlier.toString());
    assertThat(attribute(run, "agentlab.run.steps")).isEqualTo("2");
    assertThat(attribute(run, "gen_ai.usage.input_tokens")).isEqualTo("2500");
  }

  @Test
  void shouldSayInTheTraceThatTheEditorPassedNoDraft() {
    // given
    var draft = endTurn(reply(0, storiesCiting(3, 3)));
    anthropic.stubConversation(
        draft,
        endTurn(review(6, "Shorten story 1.")),
        draft,
        endTurn(review(7, "Shorten story 1.")),
        draft,
        endTurn(review(5, "Shorten story 1.")));

    // when
    evaluatorOf("2026-02-10");

    // then
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    var run = only(spans.getFinishedSpanItems(), "newsdesk run");
    assertThat(attribute(run, "agentlab.run.outcome")).isEqualTo("ANSWERED");
    assertThat(attribute(run, "newsdesk.editor.passed")).isEqualTo("false");
    assertThat(attribute(run, "newsdesk.editor.score")).isEqualTo("7");
    assertThat(attribute(run, "newsdesk.editor.rewrites")).isEqualTo("2");
    assertThat(spans.getFinishedSpanItems())
        .filteredOn(span -> span.getName().equals("chat " + PRIMARY))
        .extracting(chat -> attribute(chat, "agentlab.stage"))
        .containsExactly("draft", "edit", "rewrite", "edit", "rewrite", "edit");
  }

  @Test
  void shouldTraceAStoredDigestWithoutCountingARun() {
    // given
    anthropic.stubConversation(endTurn(reply(0, storiesCiting(1, 1))));
    var first = baselineOf("2026-02-10");
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    spans.reset();
    summaries.list.clear();
    var runs = meters.get("agentlab.runs").counters().stream().mapToDouble(Counter::count).sum();

    // when
    var again = baselineOf("2026-02-10");

    // then
    tracerProvider.forceFlush().join(5, TimeUnit.SECONDS);
    var stored = only(spans.getFinishedSpanItems(), "newsdesk stored digest");
    assertThat(attribute(stored, "newsdesk.stored.variant")).isEqualTo("baseline");
    assertThat(attribute(stored, "newsdesk.stored.outcome")).isEqualTo("ANSWERED");
    assertThat(attribute(stored, "newsdesk.stored.run_id")).isEqualTo(first.runId().toString());
    assertThat(attribute(stored, "newsdesk.stored.built_at")).isEqualTo(again.builtAt().toString());
    assertThat(attribute(stored, "agentlab.run.cost_usd")).isNull();
    assertThat(spans.getFinishedSpanItems())
        .extracting(SpanData::getName)
        .doesNotContain("newsdesk run", "chat " + PRIMARY);
    assertThat(summaries.list).isEmpty();
    assertThat(meters.get("agentlab.runs").counters().stream().mapToDouble(Counter::count).sum())
        .isEqualTo(runs);
  }
}
