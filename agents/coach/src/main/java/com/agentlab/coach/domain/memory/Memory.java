package com.agentlab.coach.domain.memory;

import com.agentlab.coach.domain.session.Learner;

import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

@Builder(toBuilder = true)
public record Memory(
    UUID id,
    Learner learner,
    MemoryKind kind,
    String statement,
    String quote,
    UUID session,
    int turn,
    Instant rememberedAt,
    @Nullable Instant endedAt,
    @Nullable UUID supersededBy) {}
