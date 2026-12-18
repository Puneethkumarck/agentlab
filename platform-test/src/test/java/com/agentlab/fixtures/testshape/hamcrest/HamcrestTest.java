package com.agentlab.fixtures.testshape.hamcrest;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import org.junit.jupiter.api.Test;

class HamcrestTest {

  @Test
  void shouldAssertWithHamcrest() {
    assertThat(1 + 1, is(2));
  }
}
