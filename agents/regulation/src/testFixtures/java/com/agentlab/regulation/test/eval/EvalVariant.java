package com.agentlab.regulation.test.eval;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public enum EvalVariant {
  ONE_SEARCH(Set.of(), Set.of(), Set.of()),
  SEARCH(Set.of("search_provisions"), Set.of("read_provision"), Set.of()),
  GRAPH(
      Set.of("search_provisions", "look_up_term"),
      Set.of("read_provision"),
      Set.of("follow_references", "look_up_term")),
  LANGGRAPH(GRAPH);

  public static final List<EvalVariant> COMPARED = List.of(ONE_SEARCH, SEARCH, GRAPH);

  private final Set<String> beginsWith;
  private final Set<String> goesOnWith;
  private final Set<String> ofTheGraph;

  EvalVariant(Set<String> beginsWith, Set<String> goesOnWith, Set<String> ofTheGraph) {
    this.beginsWith = beginsWith;
    this.goesOnWith = goesOnWith;
    this.ofTheGraph = ofTheGraph;
  }

  EvalVariant(EvalVariant sameLookups) {
    this(sameLookups.beginsWith, sameLookups.goesOnWith, sameLookups.ofTheGraph);
  }

  public static EvalVariant of(String name) {
    return Arrays.stream(values())
        .filter(variant -> variant.toString().equals(name))
        .findFirst()
        .orElseThrow(() ->
            new IllegalArgumentException(
                "Unknown variant %s, not one of %s".formatted(name, List.of(values()))));
  }

  boolean has(String tool) {
    return beginsWith.contains(tool) || goesOnWith.contains(tool) || ofTheGraph.contains(tool);
  }

  boolean looksUp() {
    return !beginsWith.isEmpty();
  }

  boolean mayBeginWith(String tool) {
    return beginsWith.contains(tool);
  }

  boolean asksTheGraphWith(String tool) {
    return ofTheGraph.contains(tool);
  }

  List<String> firstLookups() {
    return beginsWith.stream().sorted().toList();
  }

  @Override
  public String toString() {
    return name().toLowerCase(Locale.ROOT).replace('_', '-');
  }
}
