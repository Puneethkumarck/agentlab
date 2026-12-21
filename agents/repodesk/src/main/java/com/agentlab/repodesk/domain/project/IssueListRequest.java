package com.agentlab.repodesk.domain.project;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record IssueListRequest(
    @Nullable String owner,
    @Nullable String repo,
    @Nullable String state,
    @Nullable List<String> labels,
    @Nullable String since,
    @Nullable String after) {}
