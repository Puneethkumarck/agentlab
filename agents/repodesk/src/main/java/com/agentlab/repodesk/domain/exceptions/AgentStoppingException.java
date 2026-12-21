package com.agentlab.repodesk.domain.exceptions;

public final class AgentStoppingException extends InternalException {

  private AgentStoppingException(String message) {
    super(message);
  }

  public static AgentStoppingException now() {
    return new AgentStoppingException("The agent is stopping; the next start goes on");
  }
}
