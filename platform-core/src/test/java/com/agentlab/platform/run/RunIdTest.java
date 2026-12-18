package com.agentlab.platform.run;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class RunIdTest {

  @Test
  void shouldGiveEachRunItsOwnId() {
    // given
    var first = RunId.random();

    // when
    var second = RunId.random();

    // then
    assertThat(first).isNotEqualTo(second);
  }

  @Test
  void shouldPrintAsItsUuid() {
    // given
    var uuid = UUID.fromString("3f2b6c1e-8a4d-4e7f-9b1a-2c3d4e5f6a7b");

    // when
    var text = new RunId(uuid).toString();

    // then
    assertThat(text).isEqualTo("3f2b6c1e-8a4d-4e7f-9b1a-2c3d4e5f6a7b");
  }
}
