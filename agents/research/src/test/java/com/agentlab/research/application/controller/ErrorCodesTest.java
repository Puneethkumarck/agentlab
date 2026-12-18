package com.agentlab.research.application.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;

import java.util.List;

import org.junit.jupiter.api.Test;

class ErrorCodesTest {

  @Test
  void shouldNumberEachFailureKindOnce() {
    // when
    var codes =
        List.of(
            ErrorCodes.INVALID_ANSWER,
            ErrorCodes.MODEL_UNAVAILABLE,
            ErrorCodes.INVALID_REQUEST,
            ErrorCodes.INTERNAL_ERROR,
            ErrorCodes.NOT_FOUND,
            stop(RunOutcome.STEP_LIMIT),
            stop(RunOutcome.BUDGET_EXHAUSTED),
            stop(RunOutcome.TIMEOUT),
            stop(RunOutcome.STAGNATED),
            stop(RunOutcome.GUARD_TRIPPED),
            stop(RunOutcome.MODEL_REFUSED));

    // then
    assertThat(codes)
        .containsExactly(
            "AGL-RES-0001",
            "AGL-RES-0002",
            "AGL-RES-0003",
            "AGL-RES-0004",
            "AGL-RES-0005",
            "AGL-RES-0006",
            "AGL-RES-0007",
            "AGL-RES-0008",
            "AGL-RES-0009",
            "AGL-RES-0010",
            "AGL-RES-0011");
  }

  private static String stop(RunOutcome outcome) {
    return ErrorCodes.CODES.of(outcome).orElseThrow();
  }
}
