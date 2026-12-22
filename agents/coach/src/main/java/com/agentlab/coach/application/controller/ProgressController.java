package com.agentlab.coach.application.controller;

import com.agentlab.coach.api.model.ProgressResponse;
import com.agentlab.coach.application.controller.mapper.ProgressMapper;
import com.agentlab.coach.application.review.ReviewHandler;
import com.agentlab.coach.domain.session.Learner;

import lombok.RequiredArgsConstructor;

import jakarta.validation.constraints.Pattern;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(
    path = "/v1/learners/{learner}/progress",
    produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class ProgressController {

  private final ReviewHandler reviews;
  private final ProgressMapper mapper;

  @GetMapping
  public ProgressResponse progress(
      @PathVariable @Pattern(regexp = Learner.NAME, message = Learner.NAME_RULE) String learner) {
    return mapper.toResponse(reviews.progress(new Learner(learner)));
  }
}
