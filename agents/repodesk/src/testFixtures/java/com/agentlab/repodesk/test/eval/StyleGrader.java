package com.agentlab.repodesk.test.eval;

import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.Grader;

import java.util.Map;
import java.util.Optional;

public final class StyleGrader implements Grader {

  public static final String SENTENCES = "sentences";
  public static final String LONG = "long-sentences";
  public static final String PASSIVE = "passive-sentences";

  private static final int MAX_WORDS = 25;

  @Override
  public Optional<String> failure(EvalCase evalCase, CaseRun run) {
    return Optional.empty();
  }

  @Override
  public Map<String, Double> metrics(EvalCase evalCase, CaseRun run) {
    if (!run.answered()) {
      return Map.of();
    }
    var sentences = Sentences.of(AskedAnswer.of(run).text());
    return Map.of(
        SENTENCES, (double) sentences.size(),
        LONG, (double) sentences.stream().filter(one -> Sentences.words(one) > MAX_WORDS).count(),
        PASSIVE, (double) sentences.stream().filter(Sentences::isPassive).count());
  }
}
