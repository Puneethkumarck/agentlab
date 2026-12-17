package com.agentlab.research.infrastructure.engine;

import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.research.domain.report.FinalAnswer;
import com.agentlab.research.domain.report.ReportValidator;
import com.agentlab.research.domain.report.ResearchReport;
import com.agentlab.research.domain.research.ResearchRun;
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

  static ResearchRunContext start(RunId id, RunBudget budget, AuditLog audit) {
    return new ResearchRunContext(RunContext.start(id, budget, FinalAnswerTool.NAME, audit));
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

  RunContext platform() {
    return run;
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

  ResearchRun outcome(ReportValidator validator) {
    if (stopOutcome().filter(RunOutcome.GUARD_TRIPPED::equals).isPresent()) {
      return new ResearchRun.Stopped(id(), RunOutcome.GUARD_TRIPPED);
    }
    return finalAnswer()
        .map(answer -> answered(answer, validator))
        .or(() -> stopOutcome().map(stop -> new ResearchRun.Stopped(id(), stop)))
        .orElseGet(() -> new ResearchRun.InvalidAnswer(id()));
  }

  private ResearchRun answered(FinalAnswer answer, ReportValidator validator) {
    var fetched = sources.all();
    if (!validator.validate(answer, fetched).isValid()) {
      return new ResearchRun.InvalidAnswer(id());
    }
    if (answer.missingPart() != null) {
      return new ResearchRun.NotFound(id(), answer.missingPart());
    }
    return new ResearchRun.Answered(
        id(), new ResearchReport(answer.answer(), answer.citations(), fetched));
  }

  boolean startRepair() {
    if (repaired.compareAndSet(false, true)) {
      finalAnswer.set(null);
      return true;
    }
    return false;
  }
}
