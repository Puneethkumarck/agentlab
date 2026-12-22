package com.agentlab.coach.domain.memory;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

public record NewMemory(
    UUID id, MemoryKind kind, String statement, String quote, @Nullable UUID replaces) {}
