package com.agentlab.regulation.domain.answer;

import com.agentlab.regulation.domain.search.SearchResult;

public record ShownProvision(SearchResult result, boolean shortened) {}
