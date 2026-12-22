package com.agentlab.regulation.domain.search;

import com.agentlab.regulation.domain.corpus.ProvisionText;

import org.jspecify.annotations.Nullable;

public record FoundProvision(SearchResult result, @Nullable ProvisionText whole) {}
