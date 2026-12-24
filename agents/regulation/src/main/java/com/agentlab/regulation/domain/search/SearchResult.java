package com.agentlab.regulation.domain.search;

import com.agentlab.regulation.domain.corpus.ProvisionAddress;

import lombok.Builder;

import org.jspecify.annotations.Nullable;

@Builder(toBuilder = true)
public record SearchResult(
    ProvisionAddress address,
    String pinpoint,
    String articleTitle,
    String text,
    @Nullable Integer meaningRank,
    @Nullable Integer wordRank,
    String jurisdiction) {}
