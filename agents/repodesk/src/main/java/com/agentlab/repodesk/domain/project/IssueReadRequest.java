package com.agentlab.repodesk.domain.project;

import org.jspecify.annotations.Nullable;

public record IssueReadRequest(
    @Nullable String owner,
    @Nullable String repo,
    @Nullable String method,
    @Nullable Integer issueNumber,
    @Nullable Integer page) {}
