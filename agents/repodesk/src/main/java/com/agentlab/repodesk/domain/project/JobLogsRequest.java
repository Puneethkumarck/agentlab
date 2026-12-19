package com.agentlab.repodesk.domain.project;

import org.jspecify.annotations.Nullable;

public record JobLogsRequest(
    @Nullable String owner, @Nullable String repo, @Nullable Long jobId, @Nullable Long runId) {}
