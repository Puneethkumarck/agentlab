package com.agentlab.platform.telemetry;

import static com.agentlab.platform.TestUtils.onlyJson;
import static com.agentlab.platform.run.RunFixtures.run;
import static com.agentlab.platform.run.RunFixtures.runWithTwoCalls;
import static com.agentlab.platform.telemetry.TelemetryFixtures.keyValues;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.run.ModelCall;
import com.agentlab.platform.run.ModelPrice;
import com.agentlab.platform.run.ModelPrices;
import com.agentlab.platform.run.PaidUsage;
import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunFixtures;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.StageOutputs;
import com.agentlab.platform.run.TokenUsage;
import com.agentlab.platform.telemetry.TelemetryFixtures.Capturing;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

class RunTelemetryTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final RunId RUN_ID =
      new RunId(UUID.fromString("7f1f2c9e-0c55-4c43-9a43-0f3d1c2b7a10"));
  private static final String OPUS = "claude-opus-5-5";
  private static final ModelPrice OPUS_PRICE =
      new ModelPrice(
          new BigDecimal("4"), new BigDecimal("20"), new BigDecimal("0.20"), new BigDecimal("5"));

  private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
  private final List<Observation.Context> stopped = new CopyOnWriteArrayList<>();
  private final ObservationRegistry observations = ObservationRegistry.create();
  private final Logger logger = (Logger) LoggerFactory.getLogger(RunTelemetry.LOGGER);
  private final ListAppender<ILoggingEvent> appender = new ListAppender<>();
  private final AtomicLong nanos = new AtomicLong();
  private final RunTelemetry telemetry =
      new RunTelemetry("research", observations, meters, new ModelPrices(Map.of(OPUS, OPUS_PRICE)));

  @BeforeEach
  void attach() {
    observations.observationConfig().observationHandler(new Capturing(stopped));
    appender.start();
    logger.addAppender(appender);
  }

  @AfterEach
  void detach() {
    logger.detachAppender(appender);
  }

  @Test
  void shouldSpanCountAndSummariseAnsweredRun() {
    // given
    var run = runWithTwoCalls(RUN_ID, OPUS, nanos);
    var span = telemetry.start(RUN_ID, OPUS);

    // when
    span.finish(run, "ANSWERED", "research-system@v5,research-question@v2");

    // then
    var cost = OPUS_PRICE.cost(new TokenUsage(3_500, 200, 2_300, 2_300));
    var context = stopped.getFirst();
    assertThat(context.getName()).isEqualTo(RunTelemetry.RUN_OBSERVATION);
    assertThat(keyValues(context))
        .containsEntry("agentlab.agent", "research")
        .containsEntry("agentlab.run.outcome", "ANSWERED")
        .containsEntry("agentlab.run.id", RUN_ID.toString())
        .containsEntry("agentlab.run.steps", "2")
        .containsEntry("gen_ai.usage.input_tokens", "3500")
        .containsEntry("gen_ai.usage.output_tokens", "200")
        .containsEntry("gen_ai.usage.cache_read.input_tokens", "2300")
        .containsEntry("gen_ai.usage.cache_creation.input_tokens", "2300")
        .containsEntry("agentlab.run.cost_usd", cost.toPlainString())
        .containsEntry("gen_ai.request.model", OPUS)
        .containsEntry("agentlab.run.prompts", "research-system@v5,research-question@v2");
    assertThat(
            meters
                .get("agentlab.runs")
                .tags("agent", "research", "outcome", "ANSWERED")
                .counter()
                .count())
        .isEqualTo(1);
    assertThat(meters.get("agentlab.run.steps").summary().totalAmount()).isEqualTo(2);
    assertThat(meters.get("agentlab.run.tokens").tag("kind", "cache_read").summary().totalAmount())
        .isEqualTo(2_300);
    assertThat(meters.get("agentlab.run.cost").summary().totalAmount())
        .isEqualTo(cost.doubleValue());
    assertThat(meters.get("agentlab.run.cache.saved").summary().totalAmount())
        .isEqualTo(
            OPUS_PRICE.cacheEffect(new TokenUsage(0, 0, 2_300, 0)).savedByReads().doubleValue());
    assertThat(meters.get("agentlab.run.cache.extra").summary().totalAmount())
        .isEqualTo(
            OPUS_PRICE.cacheEffect(new TokenUsage(0, 0, 0, 2_300)).extraForWrites().doubleValue());
    assertThat(meters.get("agentlab.run.duration").timer().count()).isEqualTo(1);
    assertThat(meters.get("agentlab.run.duration").timer().takeSnapshot().percentileValues())
        .extracting(value -> value.percentile())
        .containsExactly(0.5, 0.99);
    assertThat(onlyJson(appender))
        .isEqualTo(
            JSON.readTree(
                "{\"event\":\"run_summary\",\"agent\":\"research\",\"runId\":\""
                    + RUN_ID
                    + "\","
                    + "\"outcome\":\"ANSWERED\",\"steps\":2,\"inputTokens\":3500,"
                    + "\"outputTokens\":200,\"cacheReadTokens\":2300,\"cacheWriteTokens\":2300,"
                    + "\"costUsd\":"
                    + cost.toPlainString()
                    + ",\"latencyMillis\":0,"
                    + "\"model\":\""
                    + OPUS
                    + "\","
                    + "\"prompts\":\"research-system@v5,research-question@v2\"}"));
  }

  @Test
  void shouldNameTheVariantOnTheSpanAndInTheSummary() {
    // given
    var run = run(RUN_ID, nanos);
    var span = telemetry.start(RUN_ID, OPUS, "baseline");

    // when
    span.finish(run, "NOT_FOUND", "p");

    // then
    assertThat(keyValues(stopped.getFirst())).containsEntry("agentlab.run.variant", "baseline");
    assertThat(onlyJson(appender).get("variant").asString()).isEqualTo("baseline");
  }

  @Test
  void shouldCountARunWithoutACacheWithZero() {
    // given
    var run = run(RUN_ID, nanos);
    run.recordCall(new ModelCall(OPUS, new TokenUsage(3_000, 100, 0, 0)));
    var span = telemetry.start(RUN_ID, OPUS);

    // when
    span.finish(run, "ANSWERED", "p");

    // then
    assertThat(List.of("agentlab.run.cache.saved", "agentlab.run.cache.extra"))
        .allSatisfy(name -> {
          assertThat(meters.get(name).summary().count()).isEqualTo(1);
          assertThat(meters.get(name).summary().totalAmount()).isZero();
        });
  }

  @Test
  void shouldSummariseRunWithoutModelCall() {
    // given
    var run = run(RUN_ID, nanos);
    var span = telemetry.start(RUN_ID, OPUS);

    // when
    span.finish(run, "GUARD_TRIPPED", "research-system@v5,research-question@v2");

    // then
    var summary = onlyJson(appender);
    assertThat(summary.get("outcome").asString()).isEqualTo("GUARD_TRIPPED");
    assertThat(summary.get("model").asString()).isEqualTo(OPUS);
    assertThat(summary.get("costUsd").decimalValue()).isEqualByComparingTo(BigDecimal.ZERO);
  }

  @Test
  void shouldEndRunSpanWithErrorWhenRunFails() {
    // given
    var run = runWithTwoCalls(RUN_ID, OPUS, nanos);
    var span = telemetry.start(RUN_ID, OPUS);
    var failure = new IllegalStateException("model down");
    span.fail(failure);

    // when
    span.finish(run, RunTelemetry.ERROR, "research-system@v5,research-question@v2");

    // then
    assertThat(stopped.getFirst().getError()).isSameAs(failure);
    assertThat(meters.get("agentlab.runs").tag("outcome", "error").counter().count()).isEqualTo(1);
    assertThat(onlyJson(appender).get("outcome").asString()).isEqualTo("error");
  }

  @Test
  void shouldMakeRunSpanCurrentWhileRunIsOpen() {
    // given
    var span = telemetry.start(RUN_ID, OPUS);
    var current = observations.getCurrentObservation();

    // when
    span.finish(runWithTwoCalls(RUN_ID, OPUS, nanos), "ANSWERED", "p");

    // then
    assertThat(current).isNotNull();
    assertThat(current.getContext().getName()).isEqualTo(RunTelemetry.RUN_OBSERVATION);
    assertThat(observations.getCurrentObservation()).isNull();
  }

  @Test
  void shouldFinishOnlyOnce() {
    // given
    var span = telemetry.start(RUN_ID, OPUS);
    var run = runWithTwoCalls(RUN_ID, OPUS, nanos);
    span.finish(run, "ANSWERED", "p");

    // when/then
    assertThatThrownBy(() -> span.finish(run, "ANSWERED", "p"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("Run " + RUN_ID + " already finished");
  }

  @Test
  void shouldSpanAChildRunUnderItsParentWithoutCountingItAsARun() {
    // given
    var parent = RunFixtures.workflow();
    var runSpan = telemetry.start(parent.id(), OPUS);
    var child = parent.children(1, 2).start().orElseThrow();
    var span = telemetry.startChild(child);
    child.reserveStep();
    child.recordCall(new ModelCall(OPUS, new TokenUsage(500, 100, 0, 0)));
    span.finish("ANSWERED");

    // when
    runSpan.finish(parent, "ANSWERED", "p");

    // then
    var context = stopped.getFirst();
    assertThat(context.getName()).isEqualTo(RunTelemetry.CHILD_RUN_OBSERVATION);
    assertThat(context.getParentObservation().getContextView()).isSameAs(stopped.getLast());
    assertThat(keyValues(context))
        .containsEntry("agentlab.run.id", child.id().toString())
        .containsEntry("agentlab.run.parent_id", parent.id().toString())
        .containsEntry("agentlab.run.outcome", "ANSWERED")
        .containsEntry("agentlab.run.steps", "1")
        .containsEntry("gen_ai.usage.input_tokens", "500")
        .containsEntry("agentlab.run.cost_usd", "0.004");
    assertThat(meters.get("agentlab.runs").counter().count()).isEqualTo(1);
    assertThat(meters.get("agentlab.run.cost").summary().totalAmount()).isEqualTo(0.004);
    assertThat(onlyJson(appender).get("runId").asString()).isEqualTo(parent.id().toString());
  }

  @Test
  void shouldNameTheEarlierRunAndCountOnlyTheResumedRunsSteps() {
    // given
    var earlier = RunId.random();
    var run =
        RunFixtures.workflow(
            RunBudget.defaults(), nanos, new PaidUsage(2, 5_000), StageOutputs.NONE);
    var span = telemetry.start(run.id(), OPUS, "chain");
    span.resumes(earlier);
    run.reserveStep();
    run.recordCall(new ModelCall(OPUS, new TokenUsage(500, 100, 0, 0)));

    // when
    span.finish(run, "ANSWERED", "p");

    // then
    assertThat(keyValues(stopped.getFirst()))
        .containsEntry("agentlab.run.resumed_from", earlier.toString())
        .containsEntry("agentlab.run.steps", "1")
        .containsEntry("gen_ai.usage.input_tokens", "500")
        .containsEntry("agentlab.run.cost_usd", "0.004");
    assertThat(onlyJson(appender).get("resumedFrom").asString()).isEqualTo(earlier.toString());
  }

  @Test
  void shouldRefuseAnAttributeForAFinishedRun() {
    // given
    var span = telemetry.start(RUN_ID, OPUS);
    span.finish(RunFixtures.workflow(), "ANSWERED", "p");

    // when/then
    assertThatThrownBy(() -> span.tag("newsdesk.editor.score", "7"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("Run " + RUN_ID + " already finished");
  }

  @Test
  void shouldPutAnAgentsOwnAttributeOnTheSpanAndOnNoMeter() {
    // given
    var span = telemetry.start(RUN_ID, OPUS);
    span.tag("newsdesk.editor.score", "7");

    // when
    span.finish(RunFixtures.workflow(), "ANSWERED", "p");

    // then
    assertThat(keyValues(stopped.getFirst())).containsEntry("newsdesk.editor.score", "7");
    assertThat(meters.getMeters())
        .allSatisfy(meter -> assertThat(meter.getId().getTag("newsdesk.editor.score")).isNull());
  }
}
