package com.agentlab.fixtures.testshape.helpermethod;

import org.junit.jupiter.api.Test;

class HelperMethodTest {

  @Test
  void shouldUseHelper() {
    greeting();
  }

  private String greeting() {
    return "hello";
  }
}
