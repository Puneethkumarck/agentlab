package com.agentlab.research.application.controller;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.RunOutcome;

import lombok.NoArgsConstructor;

import java.util.Map;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class ErrorCodes {

  public static final String INVALID_ANSWER = code(3);

  private static final Map<RunOutcome, String> BY_OUTCOME =
      Map.of(RunOutcome.INVALID_ANSWER, INVALID_ANSWER);

  public static @Nullable String forOutcome(RunOutcome outcome) {
    return BY_OUTCOME.get(outcome);
  }

  static String code(int number) {
    if (number < 1 || number > 9999) {
      throw new IllegalArgumentException("Error code number out of range: " + number);
    }
    return "AGL-RES-%04d".formatted(number);
  }
}
