package com.agentlab.regulation.api.model;

import org.jspecify.annotations.Nullable;

public record SearchResultResponse(
    String address,
    String pinpoint,
    String articleTitle,
    String text,
    @Nullable Integer meaningRank,
    @Nullable Integer wordRank) {}
