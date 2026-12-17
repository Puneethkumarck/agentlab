package com.agentlab.platform.eval;

import com.agentlab.platform.run.TokenUsage;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

import org.jspecify.annotations.Nullable;

public record CaseRun(
    String outcome,
    @Nullable String answer,
    List<Integer> citations,
    int sources,
    List<ToolCall> toolCalls,
    List<String> toolResults,
    TokenUsage usage,
    BigDecimal cost,
    Duration latency) {

  public static final String ANSWERED = "ANSWERED";

  public CaseRun {
    citations = List.copyOf(citations);
    toolCalls = List.copyOf(toolCalls);
    toolResults = List.copyOf(toolResults);
  }

  public boolean answered() {
    return ANSWERED.equals(outcome);
  }
}
