package com.agentlab.coach.application.controller;

import com.agentlab.coach.api.model.MemoryResponse;
import com.agentlab.coach.application.controller.mapper.MemoryMapper;
import com.agentlab.coach.application.memory.MemoryHandler;
import com.agentlab.coach.domain.session.Learner;

import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/v1/learners/{learner}", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class LearnerController {

  private final MemoryHandler memories;
  private final MemoryMapper mapper;

  @GetMapping("/memories")
  public List<MemoryResponse> list(
      @PathVariable @Pattern(regexp = Learner.NAME, message = Learner.NAME_RULE) String learner) {
    return mapper.toResponse(memories.list(new Learner(learner)));
  }

  @DeleteMapping("/memories/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(
      @PathVariable @Pattern(regexp = Learner.NAME, message = Learner.NAME_RULE) String learner,
      @PathVariable UUID id) {
    memories.delete(new Learner(learner), id);
  }

  @DeleteMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteEverything(
      @PathVariable @Pattern(regexp = Learner.NAME, message = Learner.NAME_RULE) String learner) {
    memories.deleteEverything(new Learner(learner));
  }
}
