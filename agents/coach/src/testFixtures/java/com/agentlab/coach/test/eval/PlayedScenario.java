package com.agentlab.coach.test.eval;

import java.math.BigDecimal;
import java.util.List;

import org.jspecify.annotations.Nullable;

public record PlayedScenario(
    String input, List<PlayedStep> steps, @Nullable String error, BigDecimal lostUsd) {

  public PlayedScenario {
    steps = List.copyOf(steps);
  }

  public boolean hasEnded() {
    return error == null;
  }

  public BigDecimal spent() {
    return steps.stream().map(step -> step.measured().costUsd()).reduce(lostUsd, BigDecimal::add);
  }

  public List<PlayedStep> graded() {
    return steps.stream().filter(step -> step.kind() != PlayedStep.Kind.CLOSE).toList();
  }
}
