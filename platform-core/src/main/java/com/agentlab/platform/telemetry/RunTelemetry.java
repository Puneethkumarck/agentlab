package com.agentlab.platform.telemetry;

import com.agentlab.platform.run.ModelPrices;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.TokenUsage;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.LinkedHashMap;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RunTelemetry {

  public static final String LOGGER = "agentlab.run";
  public static final String RUN_OBSERVATION = "agentlab.run";
  public static final String CHILD_RUN_OBSERVATION = "agentlab.child.run";
  public static final String ERROR = "error";

  private static final Logger RUNS = LoggerFactory.getLogger(LOGGER);
  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final String agent;
  private final ObservationRegistry observations;
  private final MeterRegistry meters;
  private final ModelPrices prices;

  public RunTelemetry(
      String agent, ObservationRegistry observations, MeterRegistry meters, ModelPrices prices) {
    this.agent = agent;
    this.observations = observations;
    this.meters = meters;
    this.prices = prices;
  }

  public RunSpan start(RunId runId, String requestedModel) {
    return start(runId, requestedModel, null);
  }

  public RunSpan start(RunId runId, String requestedModel, @Nullable String variant) {
    var observation =
        Observation.createNotStarted(RUN_OBSERVATION, observations)
            .contextualName(agent + " run")
            .lowCardinalityKeyValue("agentlab.agent", agent)
            .highCardinalityKeyValue("agentlab.run.id", runId.toString());
    if (variant != null) {
      observation.lowCardinalityKeyValue("agentlab.run.variant", variant);
    }
    observation.start();
    return new RunSpan(runId, requestedModel, variant, observation, observation.openScope());
  }

  public ChildSpan startChild(RunContext child) {
    var observation =
        Observation.createNotStarted(CHILD_RUN_OBSERVATION, observations)
            .contextualName(agent + " child run")
            .lowCardinalityKeyValue("agentlab.agent", agent)
            .highCardinalityKeyValue("agentlab.run.id", child.id().toString());
    child
        .parentId()
        .ifPresent(parent ->
            observation.highCardinalityKeyValue("agentlab.run.parent_id", parent.toString()));
    observation.start();
    return new ChildSpan(child, observation, observation.openScope());
  }

  private void describe(
      Observation observation, String outcome, int steps, TokenUsage usage, BigDecimal cost) {
    observation
        .lowCardinalityKeyValue("agentlab.run.outcome", outcome)
        .highCardinalityKeyValue("agentlab.run.steps", Integer.toString(steps))
        .highCardinalityKeyValue("gen_ai.usage.input_tokens", Long.toString(usage.input()))
        .highCardinalityKeyValue("gen_ai.usage.output_tokens", Long.toString(usage.output()))
        .highCardinalityKeyValue(
            "gen_ai.usage.cache_read.input_tokens", Long.toString(usage.cacheRead()))
        .highCardinalityKeyValue(
            "gen_ai.usage.cache_creation.input_tokens", Long.toString(usage.cacheWrite()))
        .highCardinalityKeyValue("agentlab.run.cost_usd", cost.toPlainString());
  }

  public final class ChildSpan {

    private final RunContext child;
    private final Observation observation;
    private final Observation.Scope scope;

    private ChildSpan(RunContext child, Observation observation, Observation.Scope scope) {
      this.child = child;
      this.observation = observation;
      this.scope = scope;
    }

    public void fail(Throwable failure) {
      observation.error(failure);
    }

    public void finish(String outcome) {
      try {
        describe(
            observation, outcome, child.ownSteps(), child.tokenUsage(), prices.cost(child.calls()));
      } finally {
        scope.close();
        observation.stop();
      }
    }
  }

  public final class RunSpan {

    private final RunId runId;
    private final String requestedModel;
    private final @Nullable String variant;
    private final Observation observation;
    private final Observation.Scope scope;
    private @Nullable RunId resumedFrom;
    private boolean finished;

    private RunSpan(
        RunId runId,
        String requestedModel,
        @Nullable String variant,
        Observation observation,
        Observation.Scope scope) {
      this.runId = runId;
      this.requestedModel = requestedModel;
      this.variant = variant;
      this.observation = observation;
      this.scope = scope;
    }

    public synchronized void resumes(RunId earlierRun) {
      resumedFrom = earlierRun;
      observation.highCardinalityKeyValue("agentlab.run.resumed_from", earlierRun.toString());
    }

    public synchronized void tag(String name, String value) {
      requireRunning();
      observation.highCardinalityKeyValue(name, value);
    }

    private void requireRunning() {
      if (finished) {
        throw new IllegalStateException("Run " + runId + " already finished");
      }
    }

    public void fail(Throwable failure) {
      observation.error(failure);
    }

    public synchronized void finish(RunContext run, String outcome, String prompts) {
      requireRunning();
      finished = true;
      var calls = run.calls();
      var usage = run.tokenUsage();
      var cost = prices.cost(calls);
      var model = calls.isEmpty() ? requestedModel : calls.getLast().model();
      var steps = run.ownSteps();
      var latency = run.usage().elapsed();
      try {
        describe(observation, outcome, steps, usage, cost);
        observation
            .highCardinalityKeyValue("gen_ai.request.model", model)
            .highCardinalityKeyValue("agentlab.run.prompts", prompts);
        record(outcome, steps, usage, cost, latency);
        var cache = prices.cacheEffect(calls);
        summary("agentlab.run.cache.saved", "usd", null).record(cache.savedByReads().doubleValue());
        summary("agentlab.run.cache.extra", "usd", null)
            .record(cache.extraForWrites().doubleValue());
        summarise(outcome, steps, usage, cost, latency, model, prompts);
      } finally {
        scope.close();
        observation.stop();
      }
    }

    private void record(
        String outcome, int steps, TokenUsage usage, BigDecimal cost, Duration latency) {
      Counter.builder("agentlab.runs")
          .description("Runs by outcome")
          .tags("agent", agent, "outcome", outcome)
          .register(meters)
          .increment();
      summary("agentlab.run.steps", "steps", null).record(steps);
      summary("agentlab.run.tokens", "tokens", "input").record(usage.input());
      summary("agentlab.run.tokens", "tokens", "output").record(usage.output());
      summary("agentlab.run.tokens", "tokens", "cache_read").record(usage.cacheRead());
      summary("agentlab.run.tokens", "tokens", "cache_write").record(usage.cacheWrite());
      summary("agentlab.run.cost", "usd", null).record(cost.doubleValue());
      Timer.builder("agentlab.run.duration")
          .description("Run latency")
          .tags("agent", agent)
          .publishPercentiles(0.5, 0.99)
          .register(meters)
          .record(latency);
    }

    private DistributionSummary summary(String name, String unit, @Nullable String kind) {
      var builder = DistributionSummary.builder(name).baseUnit(unit).tags("agent", agent);
      if (kind != null) {
        builder.tags("kind", kind);
      }
      return builder.register(meters);
    }

    private void summarise(
        String outcome,
        int steps,
        TokenUsage usage,
        BigDecimal cost,
        Duration latency,
        String model,
        String prompts) {
      var line = new LinkedHashMap<String, Object>();
      line.put("event", "run_summary");
      line.put("agent", agent);
      line.put("runId", runId.toString());
      if (variant != null) {
        line.put("variant", variant);
      }
      if (resumedFrom != null) {
        line.put("resumedFrom", resumedFrom.toString());
      }
      line.put("outcome", outcome);
      line.put("steps", steps);
      line.put("inputTokens", usage.input());
      line.put("outputTokens", usage.output());
      line.put("cacheReadTokens", usage.cacheRead());
      line.put("cacheWriteTokens", usage.cacheWrite());
      line.put("costUsd", cost);
      line.put("latencyMillis", latency.toMillis());
      line.put("model", model);
      line.put("prompts", prompts);
      RUNS.info("{}", JSON.writeValueAsString(line));
    }
  }
}
