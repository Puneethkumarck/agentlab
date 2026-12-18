package com.agentlab.research.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.ExpectedCall;

import lombok.NoArgsConstructor;

import java.util.Set;
import java.util.stream.Collectors;

@NoArgsConstructor(access = PRIVATE)
public final class SeedDatasetFixtures {

  public static Set<String> toolFamilies(EvalCase evalCase) {
    return evalCase.requiredCalls().stream()
        .map(ExpectedCall::tool)
        .map(tool -> tool.startsWith("wiki_") ? "wikipedia" : tool)
        .collect(Collectors.toSet());
  }
}
