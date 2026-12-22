package com.agentlab.regulation.domain.search;

import java.util.List;

public interface ProvisionSearch {

  List<SearchResult> search(SearchQuery query, Embedding embedding);
}
