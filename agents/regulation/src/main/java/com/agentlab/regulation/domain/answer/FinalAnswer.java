package com.agentlab.regulation.domain.answer;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record FinalAnswer(
    List<Claim> claims, @Nullable String missingPart, @Nullable String outsideAct) {

  public FinalAnswer {
    claims = List.copyOf(claims);
    missingPart = missingPart == null || missingPart.isBlank() ? null : missingPart.strip();
    outsideAct = outsideAct == null || outsideAct.isBlank() ? null : outsideAct.strip();
  }
}
