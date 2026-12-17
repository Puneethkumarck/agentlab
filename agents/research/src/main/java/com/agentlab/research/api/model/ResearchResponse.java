package com.agentlab.research.api.model;

import com.agentlab.platform.run.RunOutcome;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

public record ResearchResponse(
    RunOutcome outcome,
    @Nullable String errorCode,
    @Nullable UUID runId,
    @Nullable ReportResponse report) {}
