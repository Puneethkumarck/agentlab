package com.agentlab.research.infrastructure.engine;

import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.research.domain.report.FinalAnswer;
import com.agentlab.research.domain.research.RunSources;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

final class ResearchRunContext {

  private static final String KEY = "research-run";

  private final RunContext run;
  private final RunSources sources = new RunSources();
  private final AtomicReference<FinalAnswer> finalAnswer = new AtomicReference<>();
  private final AtomicBoolean repaired = new AtomicBoolean();

  ResearchRunContext(RunContext run) {
    this.run = run;
  }

  static ResearchRunContext start(RunId id, RunBudget budget) {
    return new ResearchRunContext(RunContext.start(id, budget, FinalAnswerTool.NAME));
  }

  static ResearchRunContext from(ToolContext context) {
    return (ResearchRunContext) context.getContext().get(KEY);
  }

  static Optional<ResearchRunContext> from(Prompt prompt) {
    return prompt.getOptions() instanceof ToolCallingChatOptions options
            && options.getToolContext() != null
            && options.getToolContext().get(KEY) instanceof ResearchRunContext run
        ? Optional.of(run)
        : Optional.empty();
  }

  Map<String, Object> asToolContext() {
    return Map.of(KEY, this, RunContext.KEY, run);
  }

  RunId id() {
    return run.id();
  }

  Optional<RunOutcome> stopOutcome() {
    return run.stopOutcome();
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
