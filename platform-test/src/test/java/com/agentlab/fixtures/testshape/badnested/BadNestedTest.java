package com.agentlab.fixtures.testshape.badnested;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class BadNestedTest {

  @Nested
  class Search {

    @Test
    void shouldFind() {}
  }
}
