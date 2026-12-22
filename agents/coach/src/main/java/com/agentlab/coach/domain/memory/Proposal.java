package com.agentlab.coach.domain.memory;

import org.jspecify.annotations.Nullable;

public record Proposal(
    @Nullable MemoryKind kind, String statement, String quote, @Nullable String replaces) {

  public Proposal {
    statement = statement.replace('\0', ' ').replaceAll("\\s+", " ").strip();
    replaces = replaces == null || replaces.isBlank() ? null : replaces.strip();
  }
}
