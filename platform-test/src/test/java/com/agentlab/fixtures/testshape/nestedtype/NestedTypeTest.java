package com.agentlab.fixtures.testshape.nestedtype;

import org.junit.jupiter.api.Test;

class NestedTypeTest {

  @Test
  void shouldUseNestedType() {
    new Reply("hello").text();
  }

  record Reply(String text) {}
}
