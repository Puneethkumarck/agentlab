package com.agentlab.coach.api.model;

import lombok.Builder;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

@Builder(toBuilder = true)
public record SessionResponse(
    UUID id,
    String learner,
    Instant openedAt,
    @Nullable Instant closedAt,
    List<StoredTurnResponse> turns,
    @Nullable ForkPointResponse forkedFrom) {

  public record ForkPointResponse(UUID session, int turn) {}

  @Builder
  public record StoredTurnResponse(
      int number,
      UUID runId,
      Instant at,
      String message,
      @Nullable String material,
      ReplyResponse reply) {}
}
