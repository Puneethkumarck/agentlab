package com.agentlab.coach.domain.turn;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class GivenConcepts {

  private final Set<String> usedInEarlierTurns;
  private final Map<String, Integer> firstStep = new ConcurrentHashMap<>();

  public GivenConcepts(Set<String> usedInEarlierTurns) {
    this.usedInEarlierTurns = Set.copyOf(usedInEarlierTurns);
  }

  public void add(String concept, int step) {
    firstStep.merge(concept, step, Math::min);
  }

  public boolean before(int step, String concept) {
    return usedInEarlierTurns.contains(concept) || firstStep.getOrDefault(concept, step) < step;
  }
}
