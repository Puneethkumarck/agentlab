package com.agentlab.newsdesk.api.model;

import com.agentlab.platform.run.RunOutcome;

import lombok.Builder;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

@Builder
public record DigestRunResponse(
    RunOutcome outcome,
    @Nullable String errorCode,
    UUID runId,
    @Nullable UUID resumedFrom,
    boolean stored,
    @Nullable Instant builtAt,
    @Nullable String stage,
    @Nullable List<String> feedsWithGap,
    @Nullable DigestResponse digest) {}
