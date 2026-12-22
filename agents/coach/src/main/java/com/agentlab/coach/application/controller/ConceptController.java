package com.agentlab.coach.application.controller;

import com.agentlab.coach.api.model.ConceptResponse;
import com.agentlab.coach.api.model.ConceptsResponse;
import com.agentlab.coach.application.controller.mapper.ConceptMapper;
import com.agentlab.coach.domain.course.Course;

import lombok.RequiredArgsConstructor;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/v1/concepts", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class ConceptController {

  private final Course course;
  private final ConceptMapper mapper;

  @GetMapping
  public ConceptsResponse concepts() {
    return mapper.toResponse(course);
  }

  @GetMapping("/{id}")
  public ConceptResponse concept(@PathVariable String id) {
    return mapper.toResponse(course.concept(id));
  }
}
