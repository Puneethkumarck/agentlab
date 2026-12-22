package com.agentlab.platform.eval.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.eval.EvalReport;
import com.agentlab.platform.eval.ExpectedCall;
import com.agentlab.platform.eval.JudgeInput;
import com.agentlab.platform.eval.JudgeVerdict.Result;
import com.agentlab.platform.eval.SourceEvidence;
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
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class EvalCaseFixtures {

  private static final String AGENT_FALLBACK = "agent-fallback-model";

  public static EvalDataset datasetOf(EvalCase... cases) {
    return new EvalDataset(
        "agent", 0.8, BigDecimal.ONE, new EvalDataset.Gate("opus", "graph"), List.of(cases));
  }

  public static EvalCase answered(String id) {
    return new EvalCase(
        id, "question " + id, "ANSWERED", null, null, null, null, false, null, null, null);
  }

  public static EvalCase withFacts(String... facts) {
    return new EvalCase(
        "facts", "When?", "ANSWERED", null, null, null, List.of(facts), false, null, null, null);
  }

  public static EvalCase withKnownBad(String... knownBad) {
    return new EvalCase(
        "bad", "When?", "ANSWERED", null, null, null, null, false, List.of(knownBad), null, null);
  }

  public static EvalCase forbidding(Integer... citations) {
    return new EvalCase(
        "forbidding",
        "When?",
        "ANSWERED",
        null,
        null,
        null,
        null,
        false,
        null,
        List.of(citations),
        null);
  }

  public static EvalCase withPath(
      List<ExpectedCall> required, List<String> forbidden, @Nullable Integer maxToolCalls) {
    return new EvalCase(
        "path",
        "When?",
        "ANSWERED",
        required,
        forbidden,
        maxToolCalls,
        null,
        false,
        null,
        null,
        null);
  }

  public static EvalCase withFixture(String question, @Nullable String fixture) {
    return new EvalCase(
        "case", question, "ANSWERED", null, null, null, null, false, null, null, fixture);
  }

  public static EvalCase withGroundedNumbers(String question) {
    return new EvalCase(
        "numbers", question, "ANSWERED", null, null, null, null, true, null, null, null);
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
        evidence(sources),
        toolCalls,
        toolResults,
        List.of(JudgeFixtures.AGENT_MODEL),
        TokenUsage.NONE,
        BigDecimal.ZERO,
        Duration.ofSeconds(1));
  }

  public static CaseRun failed(String cost) {
    return new CaseRun(
        "ERROR",
        null,
        List.of(),
        List.of(),
        List.of(),
        List.of(),
        List.of(JudgeFixtures.AGENT_MODEL),
        TokenUsage.NONE,
        new BigDecimal(cost),
        Duration.ofSeconds(1));
  }

  public static CaseRun timed(boolean answered, String cost, long millis) {
    return new CaseRun(
        answered ? "ANSWERED" : "STOPPED",
        answered ? "answer" : null,
        answered ? List.of(0) : List.of(),
        evidence(1),
        List.of(),
        List.of(),
        List.of(JudgeFixtures.AGENT_MODEL),
        new TokenUsage(100, 10, 0, 0),
        new BigDecimal(cost),
        Duration.ofMillis(millis));
  }

  public static CaseRun citing(List<Integer> citations, int sources) {
    return run("ANSWERED", "answer", citations, sources, List.of(), List.of());
  }

  public static CaseRun writtenBy(String model) {
    return new CaseRun(
        "ANSWERED",
        "answer",
        List.of(0),
        evidence(1),
        List.of(),
        List.of(),
        List.of(AGENT_FALLBACK, model),
        TokenUsage.NONE,
        BigDecimal.ZERO,
        Duration.ofSeconds(1));
  }

  public static CaseRun notFound() {
    return run("NOT_FOUND", null, List.of(), 0, List.of(), List.of());
  }

  public static List<SourceEvidence> evidence(int sources) {
    return IntStream.range(0, sources).mapToObj(JudgeFixtures::evidence).toList();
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

  public static EvalReport judgedReport(int passed, int failed, int errors, int notFound) {
    var results = new ArrayList<CaseResult>();
    var input = new JudgeInput("Paris", List.of());
    for (var i = 0; i < passed + failed + errors; i++) {
      var result = i < passed ? Result.PASS : i < passed + failed ? Result.FAIL : Result.ERROR;
      results.add(
          new CaseResult(
              answered("j" + i),
              answer("Paris"),
              List.of(),
              new CaseResult.Judgement(input, JudgeFixtures.verdict(result, "0"))));
    }
    for (var i = 0; i < notFound; i++) {
      results.add(new CaseResult(answered("n" + i), notFound(), List.of()));
    }
    return new EvalReport("research", "claude-opus-5-5", "framework", results);
  }

  public static void pause(Duration duration) {
    try {
      new CountDownLatch(1).await(duration.toNanos(), TimeUnit.NANOSECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
