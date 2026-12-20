package com.agentlab.repodesk.infrastructure.engine;

import com.agentlab.platform.answer.FinalAnswerCallback;
import com.agentlab.platform.answer.RunAnswer;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.answer.AnswerValidator;
import com.agentlab.repodesk.domain.answer.FinalAnswer;
import com.agentlab.repodesk.domain.answer.RunSources;

import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.ai.chat.model.ToolContext;

final class AnswerRunContext {

  private static final String KEY = "repodesk-run";
  private static final Set<RunOutcome> NOT_ABOUT_GITHUB =
      EnumSet.of(RunOutcome.GUARD_TRIPPED, RunOutcome.MODEL_REFUSED);
  private static final Set<RunOutcome> USED_UP =
      EnumSet.of(RunOutcome.STEP_LIMIT, RunOutcome.BUDGET_EXHAUSTED);

  private final RunContext run;
  private final RunSources sources = new RunSources();
  private final RunAnswer<FinalAnswer> finalAnswer;
  private volatile boolean gitHubFailed;

  private AnswerRunContext(RunContext run, AnswerValidator validator) {
    this.run = run;
    this.finalAnswer = new RunAnswer<>(run, answer -> validator.problems(answer, sources.all()));
  }

  static AnswerRunContext start(
      RunId id, RunBudget budget, AuditLog audit, AnswerValidator validator) {
    return new AnswerRunContext(
        RunContext.start(id, budget, FinalAnswerCallback.NAME, audit), validator);
  }

  static AnswerRunContext from(ToolContext context) {
    return (AnswerRunContext) context.getContext().get(KEY);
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

  RunSources sources() {
    return sources;
  }

  RunAnswer<FinalAnswer> finalAnswer() {
    return finalAnswer;
  }

  void noteGitHubFailure() {
    gitHubFailed = true;
  }

  AnswerRun outcome() {
    var stop = run.stopOutcome();
    if (stop.filter(NOT_ABOUT_GITHUB::contains).isPresent()) {
      return new AnswerRun.Stopped(id(), stop.get());
    }
    var ended = ended(stop);
    if (!gitHubFailed || ended instanceof AnswerRun.Answered || isTooBig(ended)) {
      return ended;
    }
    var missingPart = ended instanceof AnswerRun.NotFound found ? found.missingPart() : null;
    return new AnswerRun.Unread(id(), ended.outcome(), missingPart);
  }

  private boolean isTooBig(AnswerRun ended) {
    var toldToFinish = ended instanceof AnswerRun.NotFound && !run.notices().isEmpty();
    return !sources.all().isEmpty() && (toldToFinish || USED_UP.contains(ended.outcome()));
  }

  private AnswerRun ended(Optional<RunOutcome> stop) {
    return finalAnswer
        .answer()
        .map(this::answered)
        .orElseGet(() -> new AnswerRun.Stopped(id(), stop.orElse(RunOutcome.INVALID_ANSWER)));
  }

  private AnswerRun answered(FinalAnswer answer) {
    if (!finalAnswer.problems().isEmpty()) {
      return new AnswerRun.Stopped(id(), RunOutcome.INVALID_ANSWER);
    }
    var missingPart = answer.missingPart();
    return missingPart == null
        ? AnswerRun.answered(id(), answer, sources.all())
        : new AnswerRun.NotFound(id(), missingPart);
  }
}
