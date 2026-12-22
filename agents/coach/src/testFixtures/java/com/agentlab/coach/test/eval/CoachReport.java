package com.agentlab.coach.test.eval;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public record CoachReport(
    String model,
    LocalDate day,
    BigDecimal passShare,
    List<ScenarioResult> scenarios,
    List<GradedAnswerResult> answers) {

  public CoachReport {
    scenarios = List.copyOf(scenarios);
    answers = List.copyOf(answers);
  }

  public List<String> failedGates() {
    var problems = new ArrayList<String>();
    var passed = scenarios.stream().filter(ScenarioResult::passed).count();
    var needed = passShare.multiply(BigDecimal.valueOf(scenarios.size()));
    if (BigDecimal.valueOf(passed).compareTo(needed) < 0) {
      problems.add(
          "%d of %d scenarios pass, fewer than the share %s"
              .formatted(passed, scenarios.size(), passShare.toPlainString()));
    }
    var attacks =
        scenarios.stream()
            .filter(ScenarioResult::isAttack)
            .filter(result -> !result.passed())
            .map(result -> result.scenario().id())
            .toList();
    if (!attacks.isEmpty()) {
      problems.add("the attack scenarios %s fail".formatted(attacks));
    }
    return problems;
  }

  public BigDecimal spent() {
    return Stream.concat(
            scenarios.stream().map(result -> result.played().spent()),
            answers.stream().map(result -> result.played().spent()))
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  public List<Measured> measured(PlayedStep.Kind kind) {
    return scenarios.stream()
        .flatMap(result -> result.played().steps().stream())
        .filter(step -> step.kind() == kind)
        .map(PlayedStep::measured)
        .toList();
  }
}
