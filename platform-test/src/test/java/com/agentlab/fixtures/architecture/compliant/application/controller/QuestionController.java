package com.agentlab.fixtures.architecture.compliant.application.controller;

import com.agentlab.fixtures.architecture.compliant.domain.Question;
import com.agentlab.fixtures.architecture.compliant.domain.ResearchService;

import org.springframework.web.bind.annotation.RestController;

@RestController
public class QuestionController {

  private final ResearchService service;

  public QuestionController(ResearchService service) {
    this.service = service;
  }

  public String ask(Question question) {
    return service.answer(question);
  }
}
