package com.agentlab.coach.application.controller;

import com.agentlab.coach.api.model.ForkSessionRequest;
import com.agentlab.coach.api.model.SendTurnRequest;
import com.agentlab.coach.api.model.SessionResponse;
import com.agentlab.coach.api.model.TurnResponse;
import com.agentlab.coach.application.controller.mapper.SessionMapper;
import com.agentlab.coach.application.session.SessionHandler;
import com.agentlab.coach.application.session.TurnHandler;
import com.agentlab.coach.domain.session.Learner;

import lombok.RequiredArgsConstructor;

import java.util.UUID;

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
    path = "/v1/learners/{learner}/sessions",
    produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class SessionController {

  private static final String NAME_RULE =
      "must be 1 to 64 lower-case letters, digits and hyphens, and not start with a hyphen";

  private final SessionHandler sessions;
  private final TurnHandler turns;
  private final SessionMapper mapper;

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public SessionResponse open(
      @PathVariable @Pattern(regexp = Learner.NAME, message = NAME_RULE) String learner) {
    return mapper.toResponse(sessions.open(new Learner(learner)));
  }

  @GetMapping("/{id}")
  public SessionResponse read(
      @PathVariable @Pattern(regexp = Learner.NAME, message = NAME_RULE) String learner,
      @PathVariable UUID id) {
    return mapper.toResponse(sessions.read(new Learner(learner), id));
  }

  @PostMapping("/{id}/close")
  public SessionResponse close(
      @PathVariable @Pattern(regexp = Learner.NAME, message = NAME_RULE) String learner,
      @PathVariable UUID id) {
    return mapper.toResponse(sessions.close(new Learner(learner), id));
  }

  @PostMapping("/{id}/forks")
  @ResponseStatus(HttpStatus.CREATED)
  public SessionResponse fork(
      @PathVariable @Pattern(regexp = Learner.NAME, message = NAME_RULE) String learner,
      @PathVariable UUID id,
      @Valid @RequestBody ForkSessionRequest request) {
    return mapper.toResponse(sessions.fork(new Learner(learner), id, request.afterTurn()));
  }

  @PostMapping("/{id}/turns")
  public TurnResponse send(
      @PathVariable @Pattern(regexp = Learner.NAME, message = NAME_RULE) String learner,
      @PathVariable UUID id,
      @Valid @RequestBody SendTurnRequest request) {
    return mapper.toResponse(turns.send(new Learner(learner), id, mapper.toDomain(request)));
  }
}
