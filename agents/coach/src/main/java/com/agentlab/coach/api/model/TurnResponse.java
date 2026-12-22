package com.agentlab.coach.api.model;

import com.agentlab.platform.run.RunOutcome;

import lombok.Builder;

import java.util.List;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

@Builder(toBuilder = true)
public record TurnResponse(
    RunOutcome outcome,
    @Nullable String errorCode,
    UUID runId,
    @Nullable ReplyResponse reply,
    List<RememberedResponse> remembered,
    List<RefusedMemoryResponse> refused) {

  public record RememberedResponse(UUID id, String kind, String statement) {}

  public record RefusedMemoryResponse(
      @Nullable String kind, @Nullable String statement, String reason) {}
}
