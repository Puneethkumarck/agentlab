package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.regulation.infrastructure.engine.SearchToolResult.Found;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

import org.jspecify.annotations.Nullable;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record TermToolResult(
    @Nullable List<Found> definitions, @Nullable List<String> similarTerms, @Nullable String note) {

  public TermToolResult {
    definitions = definitions == null ? List.of() : List.copyOf(definitions);
    similarTerms = similarTerms == null ? List.of() : List.copyOf(similarTerms);
  }
}
