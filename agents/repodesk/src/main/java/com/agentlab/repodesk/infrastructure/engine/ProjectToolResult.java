package com.agentlab.repodesk.infrastructure.engine;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

@JsonInclude(JsonInclude.Include.NON_NULL)
record ProjectToolResult(
    @Nullable Integer total,
    List<Map<String, Object>> items,
    @Nullable String next,
    @Nullable String cut,
    @Nullable String note) {}
