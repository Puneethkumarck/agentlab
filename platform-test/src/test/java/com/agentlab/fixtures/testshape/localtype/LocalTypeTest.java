package com.agentlab.fixtures.testshape.localtype;

import org.junit.jupiter.api.Test;

class LocalTypeTest {

  @Test
  void shouldUseLocalType() {
    record Reply(String text) {}
    new Reply("hello").text();
  }
}
