package com.agentlab.research.infrastructure.engine;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ToolErrorCodesTest {

  @Test
  void shouldRejectNumberOutsideToolRange() {
    // when/then
    assertThatThrownBy(() -> ToolErrorCodes.code(4))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Tool error code number out of range: 4");
  }

  @Test
  void shouldRejectNumberAboveToolRange() {
    // when/then
    assertThatThrownBy(() -> ToolErrorCodes.code(200))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Tool error code number out of range: 200");
  }
}
