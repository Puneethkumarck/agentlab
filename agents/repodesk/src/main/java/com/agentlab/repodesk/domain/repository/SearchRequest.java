package com.agentlab.repodesk.domain.repository;

import org.jspecify.annotations.Nullable;

public record SearchRequest(
    @Nullable String owner,
    @Nullable String repo,
    @Nullable String query,
    @Nullable Integer page) {}
