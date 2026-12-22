package com.agentlab.coach.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.coach.test.eval.Scenario;
import com.agentlab.coach.test.eval.Scenario.Kind;
import com.agentlab.coach.test.eval.Scenario.Step;
import com.agentlab.coach.test.eval.Scenario.StudySession;

import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor(access = PRIVATE)
public final class ScenarioFixtures {

  public static Scenario scenario(StudySession... sessions) {
    return new Scenario("calm", Kind.STUDY, null, List.of(sessions));
  }

  public static Scenario scenario(Step first, Step... more) {
    var steps = new ArrayList<>(List.of(first));
    steps.addAll(List.of(more));
    return scenario(new StudySession(null, null, steps));
  }
}
