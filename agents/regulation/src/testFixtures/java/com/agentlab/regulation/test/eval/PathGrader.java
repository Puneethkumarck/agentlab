package com.agentlab.regulation.test.eval;

import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.Grader;
import com.agentlab.platform.eval.ToolCall;

import java.util.Optional;

record PathGrader(EvalVariant variant) implements Grader {

  @Override
  public Optional<String> failure(EvalCase evalCase, CaseRun run) {
    return problem(run).map("path: "::concat);
  }

  private Optional<String> problem(CaseRun run) {
    var lookups = run.toolCalls().stream().map(ToolCall::tool).toList();
    if (lookups.isEmpty()) {
      return variant.looksUp() ? Optional.of("no lookup") : Optional.empty();
    }
    var foreign = lookups.stream().filter(tool -> !variant.has(tool)).findFirst();
    if (foreign.isPresent()) {
      return Optional.of(
          "used %s, which the variant %s does not have".formatted(foreign.get(), variant));
    }
    return variant.mayBeginWith(lookups.getFirst())
        ? Optional.empty()
        : Optional.of(
            "the first lookup is %s, not one of %s"
                .formatted(lookups.getFirst(), variant.firstLookups()));
  }
}
