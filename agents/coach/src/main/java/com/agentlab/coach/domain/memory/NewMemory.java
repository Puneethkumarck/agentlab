package com.agentlab.coach.domain.memory;

import lombok.Builder;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

@Builder(toBuilder = true)
public record NewMemory(
    UUID id, MemoryKind kind, String statement, String quote, @Nullable UUID replaces) {

  RefusedProposal refused(RefusalReason reason) {
    return new RefusedProposal(kind, statement, reason);
  }
}
