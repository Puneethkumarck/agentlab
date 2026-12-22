package com.agentlab.coach.api.model;

import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

@Builder(toBuilder = true)
public record MemoryResponse(
    UUID id,
    String kind,
    String statement,
    String quote,
    UUID session,
    int turn,
    Instant rememberedAt,
    @Nullable Instant endedAt,
    @Nullable UUID supersededBy) {}
