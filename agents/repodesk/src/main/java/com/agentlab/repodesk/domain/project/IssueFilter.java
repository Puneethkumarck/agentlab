package com.agentlab.repodesk.domain.project;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record IssueFilter(
    @Nullable String state, List<String> labels, @Nullable String since, @Nullable String after) {}
