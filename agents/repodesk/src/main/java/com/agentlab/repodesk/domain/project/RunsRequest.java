package com.agentlab.repodesk.domain.project;

import org.jspecify.annotations.Nullable;

public record RunsRequest(
    @Nullable String owner,
    @Nullable String repo,
    @Nullable String method,
    @Nullable String resourceId,
    @Nullable Integer page,
    @Nullable RunFilter workflowRunsFilter) {}
