package com.agentlab.regulation.api.model;

import lombok.Builder;

import java.util.List;
import java.util.Map;

import jakarta.validation.constraints.NotNull;

import org.jspecify.annotations.Nullable;

@Builder
public record ApiError(
    @NotNull String code,
    @NotNull String status,
    @NotNull String message,
    @Nullable Detail details) {

  @Builder
  public record Detail(String documentLink, @Nullable Map<String, List<String>> errors) {}
}
