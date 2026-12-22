package com.agentlab.regulation.api.model;

import com.agentlab.platform.run.RunOutcome;

import lombok.Builder;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

@Builder(toBuilder = true)
public record QuestionResponse(
    RunOutcome outcome,
    @Nullable String errorCode,
    UUID runId,
    @Nullable AnswerResponse answer,
    @Nullable String missingPart,
    @Nullable String outsideAct) {}
