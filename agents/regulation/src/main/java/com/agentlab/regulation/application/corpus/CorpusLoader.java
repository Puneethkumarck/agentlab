package com.agentlab.regulation.application.corpus;

import lombok.RequiredArgsConstructor;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class CorpusLoader implements ApplicationRunner {

  private final CorpusHandler handler;

  @Override
  public void run(ApplicationArguments arguments) {
    handler.load();
  }
}
