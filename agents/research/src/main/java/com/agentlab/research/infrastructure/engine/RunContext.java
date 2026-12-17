package com.agentlab.research.infrastructure.engine;

import com.agentlab.platform.run.RunId;
import com.agentlab.research.domain.report.FinalAnswer;
import com.agentlab.research.domain.research.RunSources;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

final class RunContext {

  private static final String KEY = "research-run";

  private final RunId id;
  private final RunSources sources = new RunSources();
  private final AtomicReference<FinalAnswer> finalAnswer = new AtomicReference<>();
  private final AtomicBoolean repaired = new AtomicBoolean();

  RunContext(RunId id) {
    this.id = id;
  }

  static RunContext from(ToolContext context) {
    return (RunContext) context.getContext().get(KEY);
  }

  static Optional<RunContext> from(Prompt prompt) {
    return prompt.getOptions() instanceof ToolCallingChatOptions options
            && options.getToolContext().get(KEY) instanceof RunContext run
        ? Optional.of(run)
        : Optional.empty();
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

  boolean startRepair() {
    if (repaired.compareAndSet(false, true)) {
      finalAnswer.set(null);
      return true;
    }
    return false;
  }
}
