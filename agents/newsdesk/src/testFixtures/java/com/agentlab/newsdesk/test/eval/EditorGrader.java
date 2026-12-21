package com.agentlab.newsdesk.test.eval;

import com.agentlab.newsdesk.domain.digest.EditorVerdict;
import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.Grader;

import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Optional;

@RequiredArgsConstructor
public final class EditorGrader implements Grader {

  private final Map<String, EditorVerdict> verdicts;

  @Override
  public Optional<String> failure(EvalCase evalCase, CaseRun run) {
    return Optional.empty();
  }

  @Override
  public Map<String, Double> metrics(EvalCase evalCase, CaseRun run) {
    var verdict = verdicts.get(evalCase.question());
    return verdict == null
        ? Map.of()
        : Map.of(
            DigestResultsTable.EDITOR_PASS,
            verdict.passed() ? 1.0 : 0.0,
            DigestResultsTable.REWRITES,
            (double) verdict.rewrites());
  }
}
