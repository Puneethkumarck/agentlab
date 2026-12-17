package com.agentlab.research.infrastructure.engine;

import com.agentlab.platform.run.RunId;
import com.agentlab.research.domain.report.FinalAnswer;
import com.agentlab.research.domain.research.RunSources;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import org.springframework.ai.chat.model.ToolContext;

final class ResearchRun {

  private static final String KEY = "research-run";

  private final RunId id;
  private final RunSources sources = new RunSources();
  private final AtomicReference<FinalAnswer> finalAnswer = new AtomicReference<>();

  ResearchRun(RunId id) {
    this.id = id;
  }

  static ResearchRun from(ToolContext context) {
    return (ResearchRun) context.getContext().get(KEY);
  }

  Map<String, Object> asToolContext() {
    return Map.of(KEY, this);
  }

  RunId id() {
    return id;
  }

  RunSources sources() {
    return sources;
  }

  void recordFinalAnswer(FinalAnswer answer) {
    finalAnswer.set(answer);
  }

  Optional<FinalAnswer> finalAnswer() {
    return Optional.ofNullable(finalAnswer.get());
  }
}
