package com.agentlab.regulation.application.corpus;

import static java.util.stream.Collectors.toMap;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.CorpusFiles;
import com.agentlab.regulation.domain.corpus.CorpusRepository;
import com.agentlab.regulation.domain.corpus.HeldAct;
import com.agentlab.regulation.domain.search.SearchEntry;
import com.agentlab.regulation.domain.search.SearchText;
import com.agentlab.regulation.domain.search.SearchTexts;
import com.agentlab.regulation.domain.search.SearchableAct;
import com.agentlab.regulation.domain.search.TextEmbedder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.stream.IntStream;

import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CorpusHandler {

  private final CorpusFiles files;
  private final TextEmbedder embedder;
  private final CorpusRepository repository;
  private final CorpusReadiness readiness;

  public void load() {
    var hash =
        "files %s, search texts %d, embedding model %s"
            .formatted(files.hash(), SearchTexts.VERSION, embedder.version());
    var stored =
        repository.replaceUnlessStored(
            hash, () -> files.read().stream().map(this::searchable).toList());
    log.info("Corpus {} hash={}", stored ? "stored" : "already stored", hash);
  }

  private SearchableAct searchable(Act act) {
    var texts = SearchTexts.of(act, embedder::fits);
    var embeddings = embedder.embedProvisions(texts.stream().map(SearchText::text).toList());
    var entries =
        IntStream.range(0, texts.size())
            .boxed()
            .collect(
                toMap(
                    index -> texts.get(index).address(),
                    index -> new SearchEntry(texts.get(index).text(), embeddings.get(index))));
    return new SearchableAct(act, entries);
  }

  public List<HeldAct> heldActs() {
    readiness.refuseUntilStored();
    return repository.heldActs();
  }
}
