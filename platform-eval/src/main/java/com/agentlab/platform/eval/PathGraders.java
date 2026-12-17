package com.agentlab.platform.eval;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public enum PathGraders implements Grader {
  TOOL_PATH {
    @Override
    public Optional<String> failure(EvalCase evalCase, CaseRun run) {
      var reasons = new ArrayList<String>();
      evalCase.requiredCalls().stream()
          .filter(expected -> run.toolCalls().stream().noneMatch(call -> matches(expected, call)))
          .forEach(expected ->
              reasons.add("no %s call with %s".formatted(expected.tool(), expected.arguments())));
      run.toolCalls().stream()
          .map(ToolCall::tool)
          .filter(evalCase.forbiddenTools()::contains)
          .distinct()
          .forEach(tool -> reasons.add("called forbidden " + tool));
      var cap = evalCase.maxToolCalls();
      if (cap != null && run.toolCalls().size() > cap) {
        reasons.add("%d tool calls, cap %d".formatted(run.toolCalls().size(), cap));
      }
      return reasons.isEmpty()
          ? Optional.empty()
          : Optional.of("tool path: " + String.join("; ", reasons));
    }
  },
  NUMBERS {
    @Override
    public Optional<String> failure(EvalCase evalCase, CaseRun run) {
      var answer = run.answer();
      if (!evalCase.groundedNumbers() || answer == null) {
        return Optional.empty();
      }
      var known =
          Stream.concat(run.toolResults().stream(), Stream.of(evalCase.question()))
              .flatMap(text -> numbers(text).stream())
              .toList();
      return numbers(answer).stream()
          .filter(number -> number.compareTo(BigDecimal.ONE) != 0)
          .filter(number -> known.stream().noneMatch(source -> grounds(source, number)))
          .findFirst()
          .map(number ->
              "numbers: %s is in no tool result or the question".formatted(number.toPlainString()));
    }
  };

  private static final Pattern NUMBER =
      Pattern.compile("\\d{1,3}(?:,\\d{3})+(?:\\.\\d+)?|\\d+(?:\\.\\d+)?");

  private static boolean matches(ExpectedCall expected, ToolCall call) {
    return expected.tool().equals(call.tool())
        && expected.arguments().entrySet().stream()
            .allMatch(argument -> has(call.arguments(), argument));
  }

  private static boolean has(Map<String, String> arguments, Map.Entry<String, String> expected) {
    var actual = arguments.get(expected.getKey());
    return actual != null
        && actual.toLowerCase(Locale.ROOT).contains(expected.getValue().toLowerCase(Locale.ROOT));
  }

  private static List<BigDecimal> numbers(String text) {
    return NUMBER
        .matcher(text)
        .results()
        .map(match -> new BigDecimal(match.group().replace(",", "")))
        .toList();
  }

  private static boolean grounds(BigDecimal source, BigDecimal number) {
    return source.setScale(Math.max(number.scale(), 0), RoundingMode.HALF_UP).compareTo(number)
        == 0;
  }
}
