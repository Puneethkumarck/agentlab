package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.exceptions.AgentStoppingException;

import org.springframework.stereotype.Component;

@Component
public class WorkGate {

  private volatile boolean closed;

  public void close() {
    closed = true;
  }

  public boolean isClosed() {
    return closed;
  }

  public void requireOpen() {
    if (closed) {
      throw AgentStoppingException.now();
    }
  }
}
