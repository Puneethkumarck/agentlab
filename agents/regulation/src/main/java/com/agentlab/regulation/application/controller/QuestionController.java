package com.agentlab.regulation.application.controller;

import com.agentlab.regulation.api.model.AskQuestionRequest;
import com.agentlab.regulation.api.model.QuestionResponse;
import com.agentlab.regulation.application.controller.mapper.QuestionMapper;
import com.agentlab.regulation.application.question.QuestionHandler;
import com.agentlab.regulation.domain.exceptions.LawsNotLoadedException;

import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;

import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/questions")
@RequiredArgsConstructor
public class QuestionController {

  private final QuestionHandler handler;
  private final QuestionMapper mapper;
  private final ApplicationAvailability availability;

  @PostMapping(produces = MediaType.APPLICATION_JSON_VALUE)
  public QuestionResponse ask(@Valid @RequestBody AskQuestionRequest request) {
    if (availability.getReadinessState() != ReadinessState.ACCEPTING_TRAFFIC) {
      throw LawsNotLoadedException.of();
    }
    return mapper.toResponse(
        handler.ask(mapper.toDomain(request), mapper.toSavedRunId(request.savedRunId())));
  }
}
