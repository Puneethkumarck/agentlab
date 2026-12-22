package com.agentlab.regulation.domain.search;

import com.agentlab.regulation.domain.corpus.CorpusRepository;
import com.agentlab.regulation.domain.corpus.HeldAct;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionText;
import com.agentlab.regulation.domain.exceptions.ProvisionNotHeldException;
import com.agentlab.regulation.domain.exceptions.SearchTooLongException;
import com.agentlab.regulation.domain.exceptions.UnknownActException;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProvisionLookup {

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

  public List<FoundProvision> find(SearchQuery query, int maxChars) {
    var left = maxChars;
    var found = new ArrayList<FoundProvision>();
    for (var result : search(query)) {
      var fits = result.text().length() <= left;
      left -= fits ? result.text().length() : 0;
      found.add(new FoundProvision(result, fits ? text(result.address()) : null));
    }
    return List.copyOf(found);
  }

  public ProvisionReading read(ProvisionAddress address) {
    return new ProvisionReading(text(address), repository.above(address));
  }

  public List<HeldAct> heldActs() {
    return repository.heldActs();
  }

  private ProvisionText text(ProvisionAddress address) {
    var held = repository.withAllBelow(address);
    if (held.isEmpty()) {
      throw ProvisionNotHeldException.at(address.toString());
    }
    return ProvisionText.of(held);
  }

  public void refuseUnknownActs(List<String> acts) {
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
