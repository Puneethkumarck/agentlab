package com.agentlab.platform.test.model;

public class ScriptExhaustedException extends IllegalStateException {

  public ScriptExhaustedException(int call) {
    super("The scripted model has no response left for call " + call);
  }
}
