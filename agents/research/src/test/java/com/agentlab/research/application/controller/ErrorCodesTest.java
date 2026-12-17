package com.agentlab.research.application.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
            ErrorCodes.STEP_LIMIT,
            ErrorCodes.BUDGET_EXHAUSTED,
            ErrorCodes.TIMEOUT,
            ErrorCodes.STAGNATED,
            ErrorCodes.GUARD_TRIPPED,
            ErrorCodes.MODEL_REFUSED);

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

  @Test
  void shouldRejectCodeAboveFourDigits() {
    // when/then
    assertThatThrownBy(() -> ErrorCodes.code(10000))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Error code number out of range: 10000");
  }

  @Test
  void shouldRejectCodeBelowOne() {
    // when/then
    assertThatThrownBy(() -> ErrorCodes.code(0))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Error code number out of range: 0");
  }
}
