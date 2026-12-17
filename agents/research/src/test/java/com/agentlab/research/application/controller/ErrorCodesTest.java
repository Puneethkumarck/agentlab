package com.agentlab.research.application.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.run.RunOutcome;

import org.junit.jupiter.api.Test;

class ErrorCodesTest {

  @Test
  void shouldGiveInvalidAnswerItsCode() {
    // when
    var code = ErrorCodes.forOutcome(RunOutcome.INVALID_ANSWER);

    // then
    assertThat(code).isEqualTo("AGL-RES-0003");
  }

  @Test
  void shouldGiveAnsweredNoCode() {
    // when
    var code = ErrorCodes.forOutcome(RunOutcome.ANSWERED);

    // then
    assertThat(code).isNull();
  }

  @Test
  void shouldRejectCodeAboveFourDigits() {
    // when/then
    assertThatThrownBy(() -> ErrorCodes.code(10000))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Error code number out of range: 10000");
  }
}
