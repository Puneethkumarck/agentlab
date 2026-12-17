package com.agentlab.fixtures.architecture.genericexception.domain;

public class ThrowsGeneric {

  public void fail() {
    throw new RuntimeException("generic");
  }
}
