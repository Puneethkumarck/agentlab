package com.agentlab.regulation.application.controller;

import com.agentlab.regulation.api.model.SearchRequest;
import com.agentlab.regulation.api.model.SearchResponse;
import com.agentlab.regulation.application.controller.mapper.SearchMapper;
import com.agentlab.regulation.domain.search.ProvisionLookup;

import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/searches")
@RequiredArgsConstructor
public class SearchController {

  private final ProvisionLookup lookup;
  private final SearchMapper mapper;

  @PostMapping(produces = MediaType.APPLICATION_JSON_VALUE)
  public SearchResponse search(@Valid @RequestBody SearchRequest request) {
    return mapper.toResponse(lookup.search(mapper.toQuery(request)));
  }
}
