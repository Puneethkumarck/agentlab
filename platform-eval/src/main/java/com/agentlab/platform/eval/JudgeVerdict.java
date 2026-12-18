package com.agentlab.platform.eval;

import java.math.BigDecimal;

public record JudgeVerdict(Result result, String reason, String promptVersion, BigDecimal cost) {

  public enum Result {
    PASS,
    FAIL,
    ERROR
  }
}
