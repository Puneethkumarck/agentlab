package com.agentlab.coach.application.controller;

import com.agentlab.coach.api.model.AnswerQuestionRequest;
import com.agentlab.coach.api.model.AnswerResponse;
import com.agentlab.coach.api.model.HintResponse;
import com.agentlab.coach.api.model.NextQuestionResponse;
import com.agentlab.coach.api.model.ShowHintRequest;
import com.agentlab.coach.application.controller.mapper.ReviewMapper;
import com.agentlab.coach.application.review.ReviewHandler;
import com.agentlab.coach.domain.session.Learner;

import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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

  @PostMapping("/{question}/hint")
  public HintResponse showHint(
      @PathVariable @Pattern(regexp = Learner.NAME, message = Learner.NAME_RULE) String learner,
      @PathVariable String question,
      @RequestBody @Valid ShowHintRequest request) {
    var hint = reviews.hint(new Learner(learner), question, request.asking());
    return new HintResponse(question, request.asking(), hint);
  }

  @PostMapping("/{question}/answers")
  public AnswerResponse answer(
      @PathVariable @Pattern(regexp = Learner.NAME, message = Learner.NAME_RULE) String learner,
      @PathVariable String question,
      @RequestBody @Valid AnswerQuestionRequest request) {
    return mapper.toResponse(
        reviews.answer(new Learner(learner), question, request.asking(), request.answer()));
  }
}
