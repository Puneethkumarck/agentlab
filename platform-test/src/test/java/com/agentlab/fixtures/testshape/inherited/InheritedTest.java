package com.agentlab.fixtures.testshape.inherited;

class InheritedTest extends AbstractInheritedBase {

  @Override
  protected String name() {
    return extra();
  }

  private String extra() {
    return "name";
  }
}
