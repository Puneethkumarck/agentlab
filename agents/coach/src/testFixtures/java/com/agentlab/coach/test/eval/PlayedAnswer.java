package com.agentlab.coach.test.eval;

import com.agentlab.platform.run.RunOutcome;

import lombok.Builder;

import java.math.BigDecimal;
import java.util.List;

import org.jspecify.annotations.Nullable;

@Builder
public record PlayedAnswer(
    String question,
    List<String> keyPoints,
    String text,
    @Nullable RunOutcome outcome,
    List<String> made,
    @Nullable Measured measured,
    @Nullable String error,
    BigDecimal lostUsd) {

  public PlayedAnswer {
    keyPoints = List.copyOf(keyPoints);
    made = List.copyOf(made);
  }

  public boolean hasEnded() {
    return error == null;
  }

  public BigDecimal spent() {
    return measured == null ? lostUsd : lostUsd.add(measured.costUsd());
  }
}
