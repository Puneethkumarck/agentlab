package com.agentlab.research.application.controller;

import com.agentlab.research.api.model.AskQuestionRequest;
import com.agentlab.research.api.model.ResearchResponse;
import com.agentlab.research.application.controller.mapper.ResearchMapper;
import com.agentlab.research.domain.research.ResearchEngine;

import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/questions")
@RequiredArgsConstructor
public class ResearchController {

  private final ResearchEngine engine;
  private final ResearchMapper mapper;

  @PostMapping(produces = MediaType.APPLICATION_JSON_VALUE)
  public ResearchResponse ask(@Valid @RequestBody AskQuestionRequest request) {
    return mapper.toResponse(engine.research(mapper.toDomain(request)));
  }
}
