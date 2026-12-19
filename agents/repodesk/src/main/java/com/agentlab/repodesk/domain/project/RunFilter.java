package com.agentlab.repodesk.domain.project;

import org.jspecify.annotations.Nullable;

public record RunFilter(
    @Nullable String actor,
    @Nullable String branch,
    @Nullable String event,
    @Nullable String status) {

  static final RunFilter NONE = new RunFilter(null, null, null, null);
}
