package com.agentlab.regulation.application.corpus;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.CorpusFiles;
import com.agentlab.regulation.domain.corpus.CorpusRepository;
import com.agentlab.regulation.domain.corpus.ListedActs;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.search.SearchEntry;
import com.agentlab.regulation.domain.search.SearchTexts;
import com.agentlab.regulation.domain.search.SearchableAct;
import com.agentlab.regulation.domain.search.TextEmbedder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.List;

import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CorpusHandler {

  private final CorpusFiles files;
  private final TextEmbedder embedder;
  private final CorpusRepository repository;
  private final CorpusReadiness readiness;
  private volatile List<ActDetails> localActs = List.of();

  public void load() {
    var hash =
        "files %s, search texts %d, embedding model %s"
            .formatted(files.hash(), SearchTexts.VERSION, embedder.version());
    var stored =
        repository.replaceUnlessStored(
            hash, () -> files.read().stream().map(this::searchable).toList());
    localActs = files.localActs();
    log.info("Corpus {} hash={}", stored ? "stored" : "already stored", hash);
  }

  private SearchableAct searchable(Act act) {
    var texts = SearchTexts.of(act, embedder::fits);
    var embeddings =
        embedder
            .embedProvisions(texts.stream().flatMap(text -> text.pieces().stream()).toList())
            .iterator();
    var entries = new HashMap<ProvisionAddress, SearchEntry>();
    for (var text : texts) {
      var ofItsPieces = text.pieces().stream().map(piece -> embeddings.next()).toList();
      entries.put(text.address(), new SearchEntry(text.text(), ofItsPieces));
    }
    return new SearchableAct(act, entries);
  }

  public ListedActs acts() {
    readiness.refuseUntilStored();
    return new ListedActs(repository.heldActs(), localActs);
  }
}
