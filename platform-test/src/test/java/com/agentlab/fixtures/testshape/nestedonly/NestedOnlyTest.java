package com.agentlab.fixtures.testshape.nestedonly;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class NestedOnlyTest {

  private static String greeting() {
    return "hello";
  }

  @Nested
  class WhenGreeting {

    @Test
    void shouldGreet() {
      greeting();
    }
  }
}
