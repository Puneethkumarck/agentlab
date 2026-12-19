package com.agentlab.repodesk.infrastructure.engine;

import com.fasterxml.jackson.annotation.JsonInclude;

import org.jspecify.annotations.Nullable;

@JsonInclude(JsonInclude.Include.NON_NULL)
record RepositoryToolResult(
    @Nullable Integer source, @Nullable String path, String text, @Nullable String cut) {}
