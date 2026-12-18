package com.agentlab.platform.eval.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalReport;
import com.agentlab.platform.eval.ExpectedCall;
import com.agentlab.platform.eval.ToolCall;
import com.agentlab.platform.run.TokenUsage;

import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class EvalCaseFixtures {

  public static EvalCase answered(String id) {
    return new EvalCase(
        id, "question " + id, "ANSWERED", null, null, null, null, false, null, null);
  }

  public static EvalCase withFacts(String... facts) {
    return new EvalCase(
        "facts", "When?", "ANSWERED", null, null, null, List.of(facts), false, null, null);
  }

  public static EvalCase withKnownBad(String knownBad) {
    return new EvalCase("bad", "When?", "ANSWERED", null, null, null, null, false, knownBad, null);
  }

  public static EvalCase withPath(
      List<ExpectedCall> required, List<String> forbidden, @Nullable Integer maxToolCalls) {
    return new EvalCase(
        "path", "When?", "ANSWERED", required, forbidden, maxToolCalls, null, false, null, null);
  }

  public static EvalCase withFixture(String question, @Nullable String fixture) {
    return new EvalCase("case", question, "ANSWERED", null, null, null, null, false, null, fixture);
  }

  public static EvalCase withGroundedNumbers(String question) {
    return new EvalCase("numbers", question, "ANSWERED", null, null, null, null, true, null, null);
  }

  public static CaseRun answer(String answer) {
    return run("ANSWERED", answer, List.of(0), 1, List.of(), List.of());
  }

  public static CaseRun calls(ToolCall... calls) {
    return run("ANSWERED", "answer", List.of(0), 1, List.of(calls), List.of());
  }

  public static CaseRun answerFrom(String answer, String... toolResults) {
    return run("ANSWERED", answer, List.of(0), 1, List.of(), List.of(toolResults));
  }

  public static CaseRun run(
      String outcome,
      @Nullable String answer,
      List<Integer> citations,
      int sources,
      List<ToolCall> toolCalls,
      List<String> toolResults) {
    return new CaseRun(
        outcome,
        answer,
        citations,
        sources,
        toolCalls,
        toolResults,
        TokenUsage.NONE,
        BigDecimal.ZERO,
        Duration.ofSeconds(1));
  }

  public static CaseRun timed(boolean answered, String cost, long millis) {
    return new CaseRun(
        answered ? "ANSWERED" : "STOPPED",
        answered ? "answer" : null,
        answered ? List.of(0) : List.of(),
        1,
        List.of(),
        List.of(),
        new TokenUsage(100, 10, 0, 0),
        new BigDecimal(cost),
        Duration.ofMillis(millis));
  }

  public static ToolCall call(String tool, Map<String, String> arguments) {
    return new ToolCall(tool, arguments);
  }

  public static EvalReport reportPassing(int passed, int total, String model, String loop) {
    var results = new ArrayList<CaseResult>();
    for (var i = 0; i < total; i++) {
      results.add(
          new CaseResult(
              answered("c" + i), answer("Paris"), i < passed ? List.of() : List.of("x")));
    }
    return new EvalReport("research", model, loop, results);
  }

  public static EvalReport timedReport(String loop, String cost, long millis) {
    return new EvalReport(
        "research",
        "claude-opus-5-5",
        loop,
        List.of(
            new CaseResult(answered("a"), timed(true, cost, millis), List.of()),
            new CaseResult(answered("b"), timed(false, cost, millis), List.of("outcome"))));
  }

  public static void pause(Duration duration) {
    try {
      new CountDownLatch(1).await(duration.toNanos(), TimeUnit.NANOSECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
