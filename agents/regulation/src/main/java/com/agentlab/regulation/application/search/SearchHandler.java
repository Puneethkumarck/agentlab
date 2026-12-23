package com.agentlab.regulation.application.search;

import com.agentlab.regulation.application.corpus.CorpusReadiness;
import com.agentlab.regulation.domain.search.ProvisionLookup;
import com.agentlab.regulation.domain.search.SearchQuery;
import com.agentlab.regulation.domain.search.SearchResult;

import lombok.RequiredArgsConstructor;

import java.util.List;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SearchHandler {

  private final CorpusReadiness readiness;
  private final ProvisionLookup lookup;

  public List<SearchResult> search(SearchQuery query) {
    lookup.refuseTooLong(query.words());
    readiness.refuseUntilStored();
    return lookup.search(query);
  }
}
