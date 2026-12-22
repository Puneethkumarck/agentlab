package com.agentlab.coach.domain.memory;

import lombok.Builder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

@Builder(toBuilder = true)
public record NewMemory(
    UUID id, MemoryKind kind, String statement, String quote, @Nullable UUID replaces) {

  Optional<RefusalReason> clashWith(List<NewMemory> earlier) {
    if (replaces != null && earlier.stream().anyMatch(memory -> replaces.equals(memory.replaces))) {
      return Optional.of(RefusalReason.UNKNOWN_MEMORY);
    }
    return earlier.stream().map(NewMemory::statement).anyMatch(statement::equalsIgnoreCase)
        ? Optional.of(RefusalReason.ALREADY_REMEMBERED)
        : Optional.empty();
  }

  RefusedProposal refused(RefusalReason reason) {
    return new RefusedProposal(kind, statement, reason);
  }
}
