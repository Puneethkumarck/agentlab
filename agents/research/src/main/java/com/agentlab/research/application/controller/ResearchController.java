package com.agentlab.research.application.controller;

import com.agentlab.research.api.model.AskQuestionRequest;
import com.agentlab.research.api.model.ResearchResponse;
import com.agentlab.research.domain.question.Question;
import com.agentlab.research.domain.research.ResearchService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/questions")
@RequiredArgsConstructor
public class ResearchController {

  private final ResearchService service;
  private final ResearchResponseMapper mapper;

  @PostMapping
  public ResearchResponse ask(@RequestBody AskQuestionRequest request) {
    return mapper.toResponse(service.ask(new Question(request.question())));
  }
}
