package com.agentlab.fixtures.architecture.compliant.domain;

import org.springframework.stereotype.Service;

@Service
public class ResearchService {

  private final ResearchEngine engine;

  public ResearchService(ResearchEngine engine) {
    this.engine = engine;
  }

  public String answer(Question question) {
    return engine.research(question);
  }
}
