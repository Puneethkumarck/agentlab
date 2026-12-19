package com.agentlab.repodesk.domain.repository;

import org.jspecify.annotations.Nullable;

public record ReadRequest(
    @Nullable String owner,
    @Nullable String repo,
    @Nullable String path,
    @Nullable String ref,
    @Nullable String sha) {}
