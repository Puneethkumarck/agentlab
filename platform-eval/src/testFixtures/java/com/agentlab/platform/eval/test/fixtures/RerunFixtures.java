package com.agentlab.platform.eval.test.fixtures;

import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.answer;
import static com.agentlab.platform.eval.test.fixtures.EvalCaseFixtures.pause;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalTarget;
import com.agentlab.platform.eval.FallbackRerun;
import com.agentlab.platform.eval.Grader;
import com.agentlab.platform.eval.PrimaryModel;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@NoArgsConstructor(access = PRIVATE)
public final class RerunFixtures {

  public static final String FALLBACK = "agent-fallback-model";
  public static final Duration MAX_WAIT = Duration.ofMinutes(2);

  public static CaseRun onPrimary(String cost) {
    return served("on the primary", cost, JudgeFixtures.AGENT_MODEL);
  }

  public static CaseRun switched(String cost) {
    return served("switched", cost, JudgeFixtures.AGENT_MODEL, FALLBACK);
  }

  public static CaseRun onFallbackOnly(String cost) {
    return served("on the fallback", cost, FALLBACK);
  }

  public static Grader measuring(String metric, double value) {
    return new Grader() {
      @Override
      public Optional<String> failure(EvalCase evalCase, CaseRun run) {
        return Optional.empty();
      }

      @Override
      public Map<String, Double> metrics(EvalCase evalCase, CaseRun run) {
        return Map.of(metric, value);
      }
    };
  }

  public static FallbackRerun rerunAfter(PrimaryModel primary) {
    return new FallbackRerun(FALLBACK, primary, MAX_WAIT);
  }

  public static CircuitBreaker openFor(Duration openTime) {
    var breaker =
        CircuitBreaker.of(
            "primary", CircuitBreakerConfig.custom().waitDurationInOpenState(openTime).build());
    breaker.transitionToOpenState();
    return breaker;
  }

  private static CaseRun served(String answer, String cost, String... models) {
    var run = answer(answer);
    return new CaseRun(
        run.outcome(),
        run.answer(),
        run.citations(),
        run.sources(),
        run.toolCalls(),
        run.toolResults(),
        List.of(models),
        run.usage(),
        new BigDecimal(cost),
        run.latency());
  }

  public static final class ScriptedTarget implements EvalTarget {

    private final List<CaseRun> runs;
    private int calls;

    public ScriptedTarget(CaseRun... runs) {
      this.runs = List.of(runs);
    }

    @Override
    public CaseRun run(EvalCase evalCase) {
      return runs.get(calls++);
    }

    public int calls() {
      return calls;
    }
  }

  public static final class RecordingPrimary implements PrimaryModel {

    private final boolean closes;
    private final Duration takes;
    private final List<Duration> waits = new ArrayList<>();

    private RecordingPrimary(boolean closes, Duration takes) {
      this.closes = closes;
      this.takes = takes;
    }

    public static RecordingPrimary closed() {
      return new RecordingPrimary(true, Duration.ZERO);
    }

    public static RecordingPrimary closingAfter(Duration takes) {
      return new RecordingPrimary(true, takes);
    }

    public static RecordingPrimary stayingOpen() {
      return new RecordingPrimary(false, Duration.ZERO);
    }

    @Override
    public boolean awaitCallPermitted(Duration maxWait) {
      waits.add(maxWait);
      pause(takes);
      return closes;
    }

    public List<Duration> waits() {
      return List.copyOf(waits);
    }
  }
}
