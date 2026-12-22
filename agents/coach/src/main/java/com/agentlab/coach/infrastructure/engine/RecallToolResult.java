package com.agentlab.coach.infrastructure.engine;

import java.util.List;

public record RecallToolResult(List<RecalledSession> sessions) {

  public record RecalledSession(
      String closedOn, List<String> concepts, String hard, String nextStep) {}
}
