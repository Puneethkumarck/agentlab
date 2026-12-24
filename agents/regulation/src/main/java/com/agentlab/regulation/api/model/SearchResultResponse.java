package com.agentlab.regulation.api.model;

import lombok.Builder;

import org.jspecify.annotations.Nullable;

@Builder(toBuilder = true)
public record SearchResultResponse(
    String address,
    String pinpoint,
    String articleTitle,
    String text,
    @Nullable Integer meaningRank,
    @Nullable Integer wordRank,
    String jurisdiction) {}
