package com.agentlab.regulation.infrastructure.engine;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;

import java.util.List;

import org.jspecify.annotations.Nullable;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record SearchToolResult(List<Found> results, @Nullable String note) {

  @Builder
  public record Found(
      String address, String pinpoint, String articleTitle, String text, boolean shortened) {}
}
