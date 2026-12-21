package com.agentlab.newsdesk.domain.digest;

import static java.util.stream.Collectors.joining;

import com.agentlab.newsdesk.domain.exceptions.UnknownVariantException;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

import java.util.Arrays;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum Variant {
  BASELINE("baseline"),
  CHAIN("chain"),
  ROUTE("route"),
  PARALLEL("parallel"),
  ORCHESTRATOR_WORKERS("orchestrator-workers"),
  EVALUATOR_OPTIMIZER("evaluator-optimizer");

  public static final Variant DEFAULT = CHAIN;

  private final String id;

  public static Variant of(String id) {
    return Arrays.stream(values())
        .filter(variant -> variant.id.equals(id))
        .findFirst()
        .orElseThrow(() ->
            UnknownVariantException.knowing(
                Arrays.stream(values()).map(Variant::id).collect(joining(", "))));
  }
}
