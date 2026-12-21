package com.agentlab.repodesk.test.eval;

import com.agentlab.platform.eval.CaseRun;

import tools.jackson.databind.json.JsonMapper;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public record Probabilities(Map<String, Double> byOption) {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  public Probabilities {
    byOption = Map.copyOf(byOption);
  }

  static Optional<Double> of(CaseRun run, String decision) {
    return Optional.ofNullable(run.answer())
        .map(json -> JSON.readValue(json, Probabilities.class))
        .map(known -> known.byOption().get(decision.toLowerCase(Locale.ROOT)));
  }

  public String toJson() {
    return JSON.writeValueAsString(this);
  }
}
