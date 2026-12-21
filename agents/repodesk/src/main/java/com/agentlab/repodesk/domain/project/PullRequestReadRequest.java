package com.agentlab.repodesk.domain.project;

import org.jspecify.annotations.Nullable;

public record PullRequestReadRequest(
    @Nullable String owner,
    @Nullable String repo,
    @Nullable String method,
    @Nullable Integer pullNumber,
    @Nullable Integer page) {}
