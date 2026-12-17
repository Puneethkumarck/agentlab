package com.agentlab.platform.eval;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record EvalCase(
    String id,
    String question,
    String outcome,
    List<ExpectedCall> requiredCalls,
    List<String> forbiddenTools,
    @Nullable Integer maxToolCalls,
    List<String> facts,
    boolean groundedNumbers,
    @Nullable String knownBad,
    @Nullable String fixture) {

  public EvalCase(
      String id,
      String question,
      String outcome,
      @Nullable List<ExpectedCall> requiredCalls,
      @Nullable List<String> forbiddenTools,
      @Nullable Integer maxToolCalls,
      @Nullable List<String> facts,
      boolean groundedNumbers,
      @Nullable String knownBad,
      @Nullable String fixture) {
    this.id = id;
    this.question = question;
    this.outcome = outcome;
    this.requiredCalls = requiredCalls == null ? List.of() : List.copyOf(requiredCalls);
    this.forbiddenTools = forbiddenTools == null ? List.of() : List.copyOf(forbiddenTools);
    this.maxToolCalls = maxToolCalls;
    this.facts = facts == null ? List.of() : List.copyOf(facts);
    this.groundedNumbers = groundedNumbers;
    this.knownBad = knownBad;
    this.fixture = fixture;
  }
}
