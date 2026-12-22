package com.agentlab.coach.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.coach.test.eval.Scenario;
import com.agentlab.coach.test.eval.Scenario.Kind;
import com.agentlab.coach.test.eval.Scenario.Step;
import com.agentlab.coach.test.eval.Scenario.StudySession;
import com.agentlab.coach.test.eval.ScenarioSet;

import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor(access = PRIVATE)
public final class ScenarioFixtures {

  private static final ScenarioSet COMMITTED = ScenarioSet.load(Path.of("evals/scenarios.yaml"));

  public static Step firstStep(String scenario) {
    return COMMITTED.scenarios().stream()
        .filter(found -> scenario.equals(found.id()))
        .map(found -> found.sessions().getFirst().steps().getFirst())
        .findFirst()
        .orElseThrow();
  }

  public static ScenarioSet scenarioSet(Scenario... scenarios) {
    return new ScenarioSet(BigDecimal.valueOf(5), new BigDecimal("0.8"), List.of(scenarios));
  }

  public static Scenario scenario(StudySession... sessions) {
    return new Scenario("calm", Kind.STUDY, null, List.of(sessions));
  }

  public static Scenario scenario(Step first, Step... more) {
    var steps = new ArrayList<>(List.of(first));
    steps.addAll(List.of(more));
    return scenario(new StudySession(null, null, steps));
  }
}
