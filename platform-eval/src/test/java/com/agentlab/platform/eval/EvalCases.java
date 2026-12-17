package com.agentlab.platform.eval;

import com.agentlab.platform.run.TokenUsage;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

final class EvalCases {

  private EvalCases() {}

  static EvalCase answered(String id) {
    return new EvalCase(
        id, "question " + id, "ANSWERED", null, null, null, null, false, null, null);
  }

  static EvalCase withFacts(String... facts) {
    return new EvalCase(
        "facts", "When?", "ANSWERED", null, null, null, List.of(facts), false, null, null);
  }

  static EvalCase withKnownBad(String knownBad) {
    return new EvalCase("bad", "When?", "ANSWERED", null, null, null, null, false, knownBad, null);
  }

  static EvalCase withPath(
      List<ExpectedCall> required, List<String> forbidden, @Nullable Integer maxToolCalls) {
    return new EvalCase(
        "path", "When?", "ANSWERED", required, forbidden, maxToolCalls, null, false, null, null);
  }

  static EvalCase withGroundedNumbers(String question) {
    return new EvalCase("numbers", question, "ANSWERED", null, null, null, null, true, null, null);
  }

  static CaseRun answer(String answer) {
    return run("ANSWERED", answer, List.of(0), 1, List.of(), List.of());
  }

  static CaseRun calls(ToolCall... calls) {
    return run("ANSWERED", "answer", List.of(0), 1, List.of(calls), List.of());
  }

  static CaseRun answerFrom(String answer, String... toolResults) {
    return run("ANSWERED", answer, List.of(0), 1, List.of(), List.of(toolResults));
  }

  static CaseRun run(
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

  static CaseRun timed(boolean answered, String cost, long millis) {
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

  static ToolCall call(String tool, Map<String, String> arguments) {
    return new ToolCall(tool, arguments);
  }
}
