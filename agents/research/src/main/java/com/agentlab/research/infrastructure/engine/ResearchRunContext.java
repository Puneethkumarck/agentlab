package com.agentlab.research.infrastructure.engine;

import com.agentlab.platform.answer.FinalAnswerCallback;
import com.agentlab.platform.answer.RunAnswer;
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

import org.springframework.ai.chat.model.ToolContext;

final class ResearchRunContext {

  private static final String KEY = "research-run";

  private final RunContext run;
  private final RunSources sources = new RunSources();
  private final RunAnswer<FinalAnswer> finalAnswer;

  ResearchRunContext(RunContext run, ReportValidator validator) {
    this.run = run;
    this.finalAnswer =
        new RunAnswer<>(run, answer -> validator.validate(answer, sources.all()).problems());
  }

  static ResearchRunContext start(
      RunId id, RunBudget budget, AuditLog audit, ReportValidator validator) {
    return new ResearchRunContext(
        RunContext.start(id, budget, FinalAnswerCallback.NAME, audit), validator);
  }

  static ResearchRunContext from(ToolContext context) {
    return (ResearchRunContext) context.getContext().get(KEY);
  }

  Map<String, Object> asToolContext() {
    return Map.of(KEY, this, RunContext.KEY, run, RunAnswer.KEY, finalAnswer);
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

  RunAnswer<FinalAnswer> finalAnswer() {
    return finalAnswer;
  }

  ResearchRun outcome() {
    if (stopOutcome().filter(RunOutcome.GUARD_TRIPPED::equals).isPresent()) {
      return new ResearchRun.Stopped(id(), RunOutcome.GUARD_TRIPPED);
    }
    return finalAnswer
        .answer()
        .map(this::answered)
        .or(() -> stopOutcome().map(stop -> new ResearchRun.Stopped(id(), stop)))
        .orElseGet(() -> new ResearchRun.InvalidAnswer(id()));
  }

  private ResearchRun answered(FinalAnswer answer) {
    if (!finalAnswer.problems().isEmpty()) {
      return new ResearchRun.InvalidAnswer(id());
    }
    if (answer.missingPart() != null) {
      return new ResearchRun.NotFound(id(), answer.missingPart());
    }
    return new ResearchRun.Answered(
        id(), new ResearchReport(answer.answer(), answer.citations(), sources.all()));
  }
}
