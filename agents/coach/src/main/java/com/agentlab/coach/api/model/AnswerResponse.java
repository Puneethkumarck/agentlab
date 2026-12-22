package com.agentlab.coach.api.model;

import com.agentlab.platform.run.RunOutcome;

import lombok.Builder;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

@Builder(toBuilder = true)
public record AnswerResponse(
    RunOutcome outcome, @Nullable String errorCode, UUID runId, @Nullable ReviewResponse review) {}
