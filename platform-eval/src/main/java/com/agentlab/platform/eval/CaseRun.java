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
    List<SourceEvidence> sources,
    List<ToolCall> toolCalls,
    List<String> toolResults,
    List<String> models,
    TokenUsage usage,
    BigDecimal cost,
    Duration latency) {

  public static final String ANSWERED = "ANSWERED";

  public CaseRun {
    citations = List.copyOf(citations);
    sources = List.copyOf(sources);
    toolCalls = List.copyOf(toolCalls);
    toolResults = List.copyOf(toolResults);
    models = List.copyOf(models);
  }

  public CaseRun withLatency(Duration measured) {
    return new CaseRun(
        outcome, answer, citations, sources, toolCalls, toolResults, models, usage, cost, measured);
  }

  public boolean answered() {
    return ANSWERED.equals(outcome);
  }
}
