package com.agentlab.platform.run;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record SavedLoop(
    int steps,
    long tokens,
    @Nullable Step lastStep,
    boolean onFallbackModel,
    List<?> fallbackThinking) {

  public SavedLoop {
    fallbackThinking = List.copyOf(fallbackThinking);
  }
}
