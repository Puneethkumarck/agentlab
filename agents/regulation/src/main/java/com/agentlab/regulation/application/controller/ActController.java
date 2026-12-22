package com.agentlab.regulation.application.controller;

import com.agentlab.regulation.api.model.ActsResponse;
import com.agentlab.regulation.application.controller.mapper.ActMapper;
import com.agentlab.regulation.application.corpus.CorpusHandler;

import lombok.RequiredArgsConstructor;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/acts")
@RequiredArgsConstructor
public class ActController {

  private final CorpusHandler handler;
  private final ActMapper mapper;

  @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
  public ActsResponse acts() {
    return mapper.toResponse(handler.heldActs());
  }
}
