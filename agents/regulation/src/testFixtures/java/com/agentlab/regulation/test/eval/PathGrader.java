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
      return Optional.of("no lookup");
    }
    var foreign = lookups.stream().filter(tool -> !variant.tools().contains(tool)).findFirst();
    if (foreign.isPresent()) {
      return Optional.of(
          "used %s, which the variant %s does not have".formatted(foreign.get(), variant));
    }
    if (!lookups.getFirst().equals(variant.firstLookup())) {
      return Optional.of(
          "the first lookup is %s, not %s".formatted(lookups.getFirst(), variant.firstLookup()));
    }
    return lookups.size() > variant.maxLookups()
        ? Optional.of("%d lookups, at most %d".formatted(lookups.size(), variant.maxLookups()))
        : Optional.empty();
  }
}
