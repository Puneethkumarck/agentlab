package com.agentlab.fixtures.architecture.compliant.domain;

import lombok.RequiredArgsConstructor;

import jakarta.validation.constraints.NotBlank;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class ReportValidator {

  private final ResearchEngine engine;

  @Transactional(readOnly = true)
  public boolean isAnswerable(@NotBlank String text) {
    return !engine.research(new Question(text, null)).isBlank();
  }
}
