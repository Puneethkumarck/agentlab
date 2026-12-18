package com.agentlab.fixtures.testshape.junitassert;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class JunitAssertTest {

  @Test
  void shouldAssertWithJunit() {
    Assertions.assertEquals(2, 1 + 1);
  }
}
