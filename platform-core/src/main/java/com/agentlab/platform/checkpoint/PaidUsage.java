package com.agentlab.platform.checkpoint;

public record PaidUsage(int steps, long tokens) {

  public static final PaidUsage NONE = new PaidUsage(0, 0);

  public PaidUsage {
    if (steps < 0 || tokens < 0) {
      throw new IllegalArgumentException(
          "usage must not be negative: %d steps, %d tokens".formatted(steps, tokens));
    }
  }
}
