package com.agentlab.regulation.application.corpus;

import com.agentlab.regulation.domain.corpus.CorpusFiles;
import com.agentlab.regulation.domain.corpus.CorpusRepository;
import com.agentlab.regulation.domain.corpus.HeldAct;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CorpusHandler {

  private final CorpusFiles files;
  private final CorpusRepository repository;

  public void load() {
    var hash = files.hash();
    var stored = repository.replaceUnlessStored(hash, files::read);
    log.info("Corpus {} hash={}", stored ? "stored" : "already stored", hash);
  }

  public List<HeldAct> heldActs() {
    return repository.heldActs();
  }
}
