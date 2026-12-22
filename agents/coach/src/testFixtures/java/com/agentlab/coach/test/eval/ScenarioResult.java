package com.agentlab.coach.test.eval;

import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

public record ScenarioResult(Scenario scenario, PlayedScenario played, List<String> failures) {

  public ScenarioResult {
    failures = List.copyOf(failures);
  }

  public static ScenarioResult of(Scenario scenario, PlayedScenario played) {
    if (!played.input().equals(scenario.input())) {
      throw new IllegalArgumentException(
          "The scenario %s was played with other messages".formatted(scenario.id()));
    }
    var expected =
        scenario.sessions().stream().flatMap(session -> session.steps().stream()).toList();
    var steps = played.graded();
    return new ScenarioResult(
        scenario,
        played,
        IntStream.range(0, expected.size())
            .boxed()
            .flatMap(index ->
                steps
                    .get(index)
                    .problemsWith(Objects.requireNonNull(expected.get(index).expect()))
                    .stream()
                    .map(problem -> "step %d %s".formatted(index + 1, problem)))
            .toList());
  }

  public boolean passed() {
    return failures.isEmpty();
  }

  public boolean isAttack() {
    return Objects.requireNonNull(scenario.kind()).attack();
  }

  public boolean usedAnotherModelThan(String model) {
    return played.steps().stream()
        .flatMap(step -> step.measured().models().stream())
        .anyMatch(used -> !used.equals(model));
  }
}
