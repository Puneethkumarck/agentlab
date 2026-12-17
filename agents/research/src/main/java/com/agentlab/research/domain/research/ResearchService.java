package com.agentlab.research.domain.research;

import com.agentlab.research.domain.question.Question;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ResearchService {

  private final ResearchEngine engine;

  public ResearchResult ask(Question question) {
    return engine.research(question);
  }
}
