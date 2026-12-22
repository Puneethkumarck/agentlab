package com.agentlab.coach.application.controller;

import com.agentlab.coach.api.model.AnswerQuestionRequest;
import com.agentlab.coach.api.model.NextQuestionResponse;
import com.agentlab.coach.api.model.ReviewResponse;
import com.agentlab.coach.application.controller.mapper.ReviewMapper;
import com.agentlab.coach.application.review.ReviewHandler;
import com.agentlab.coach.domain.session.Learner;

import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(
    path = "/v1/learners/{learner}/questions",
    produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class QuestionController {

  private final ReviewHandler reviews;
  private final ReviewMapper mapper;

  @GetMapping("/next")
  public NextQuestionResponse next(
      @PathVariable @Pattern(regexp = Learner.NAME, message = Learner.NAME_RULE) String learner) {
    return mapper.toResponse(reviews.next(new Learner(learner)));
  }

  @PostMapping("/{question}/reviews")
  @ResponseStatus(HttpStatus.CREATED)
  public ReviewResponse answer(
      @PathVariable @Pattern(regexp = Learner.NAME, message = Learner.NAME_RULE) String learner,
      @PathVariable String question,
      @RequestBody @Valid AnswerQuestionRequest request) {
    var rating = mapper.toDomain(request.rating());
    return mapper.toResponse(
        reviews.answer(new Learner(learner), question, request.asking(), rating));
  }
}
