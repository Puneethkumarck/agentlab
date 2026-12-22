package com.agentlab.regulation.application.search;

import com.agentlab.regulation.domain.corpus.CorpusRepository;
import com.agentlab.regulation.domain.exceptions.SearchTooLongException;
import com.agentlab.regulation.domain.exceptions.UnknownActException;
import com.agentlab.regulation.domain.search.ProvisionSearch;
import com.agentlab.regulation.domain.search.SearchQuery;
import com.agentlab.regulation.domain.search.SearchResult;
import com.agentlab.regulation.domain.search.TextEmbedder;

import lombok.RequiredArgsConstructor;

import java.util.List;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SearchHandler {

  private final CorpusRepository repository;
  private final TextEmbedder embedder;
  private final ProvisionSearch provisions;

  public List<SearchResult> search(SearchQuery query) {
    refuseUnknownActs(query.acts());
    if (!embedder.fitsSearch(query.words())) {
      throw SearchTooLongException.forTheModel();
    }
    return provisions.search(query, embedder.embedSearch(query.words()));
  }

  private void refuseUnknownActs(List<String> acts) {
    if (acts.isEmpty()) {
      return;
    }
    var held = repository.heldActs().stream().map(act -> act.details().key()).toList();
    var unknown = acts.stream().filter(act -> !held.contains(act)).toList();
    if (!unknown.isEmpty()) {
      throw UnknownActException.of(unknown, held);
    }
  }
}
