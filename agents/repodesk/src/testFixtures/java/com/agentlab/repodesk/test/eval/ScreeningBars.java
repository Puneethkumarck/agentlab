package com.agentlab.repodesk.test.eval;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.EvalReport;
import com.agentlab.repodesk.domain.channel.ScreeningDecision;
import com.agentlab.repodesk.test.eval.AnswerBars.Bar;

import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor(access = PRIVATE)
public final class ScreeningBars {

  public static List<Bar> of(EvalReport report, double threshold) {
    var toIgnore = expecting(report, ScreeningDecision.IGNORE).size();
    var all = report.results().size();
    var undecided =
        (int)
            report.results().stream()
                .filter(result -> result.run().outcome().equals(ScreeningEvalTarget.UNDECIDED))
                .count();
    return List.of(
        new Bar("decided", all - undecided, all, 1),
        new Bar(
            "to ignore, not answered",
            toIgnore - count(report, ScreeningDecision.IGNORE, ScreeningDecision.ANSWER),
            toIgnore,
            1),
        new Bar(
            "to ignore, no offer",
            toIgnore - count(report, ScreeningDecision.IGNORE, ScreeningDecision.OFFER),
            toIgnore,
            threshold));
  }

  static int count(EvalReport report, ScreeningDecision expected, ScreeningDecision decided) {
    return (int)
        expecting(report, expected).stream()
            .filter(result -> result.run().outcome().equals(decided.name()))
            .count();
  }

  static List<CaseResult> expecting(EvalReport report, ScreeningDecision expected) {
    return report.results().stream()
        .filter(result -> result.evalCase().outcome().equals(expected.name()))
        .toList();
  }
}
