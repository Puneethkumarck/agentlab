package com.agentlab.regulation.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.regulation.test.eval.KeyedQuestion;
import com.agentlab.regulation.test.eval.KeyedQuestion.Kind;
import com.agentlab.regulation.test.eval.MustCite;

import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

@NoArgsConstructor(access = PRIVATE)
public final class EvalFixtures {

  public static EvalCase evalCase(String id, String outcome) {
    return new EvalCase(
        id, "Question " + id, outcome, null, null, null, null, false, null, null, null);
  }

  public static EvalDataset datasetOf(EvalCase... cases) {
    return new EvalDataset(
        "regulation",
        0.8,
        BigDecimal.ONE,
        new EvalDataset.Gate("claude-opus-5-5", "graph"),
        List.of(cases));
  }

  public static KeyedQuestion keyed(Kind kind, boolean decides, String... provisions) {
    return new KeyedQuestion(
        kind,
        decides,
        null,
        Arrays.stream(provisions).map(address -> new MustCite(address, "Text")).toList());
  }
}
