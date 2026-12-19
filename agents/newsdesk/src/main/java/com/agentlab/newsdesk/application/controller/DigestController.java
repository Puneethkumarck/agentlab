package com.agentlab.newsdesk.application.controller;

import com.agentlab.newsdesk.api.model.DigestRequest;
import com.agentlab.newsdesk.api.model.DigestRunResponse;
import com.agentlab.newsdesk.application.controller.mapper.DigestMapper;
import com.agentlab.newsdesk.application.digest.DigestHandler;

import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/digests")
@RequiredArgsConstructor
public class DigestController {

  private final DigestHandler handler;
  private final DigestMapper mapper;

  @PostMapping(produces = MediaType.APPLICATION_JSON_VALUE)
  public DigestRunResponse digest(@Valid @RequestBody DigestRequest request) {
    return mapper.toResponse(handler.digest(mapper.toQuery(request)));
  }
}
