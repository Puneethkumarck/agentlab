package com.agentlab.regulation.domain.answer;

import java.time.Duration;
import java.util.UUID;

public record RunHold(SavedRunId id, UUID holder, Duration lease) {

  public static RunHold on(SavedRunId id, Duration lease) {
    return new RunHold(id, UUID.randomUUID(), lease);
  }
}
