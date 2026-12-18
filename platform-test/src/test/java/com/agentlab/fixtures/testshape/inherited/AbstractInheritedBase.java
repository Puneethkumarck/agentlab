package com.agentlab.fixtures.testshape.inherited;

import org.junit.jupiter.api.Test;

abstract class AbstractInheritedBase {

  protected abstract String name();

  @Test
  void shouldHaveName() {
    name();
  }
}
