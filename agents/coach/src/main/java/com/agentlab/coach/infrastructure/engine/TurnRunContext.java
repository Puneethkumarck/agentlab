package com.agentlab.coach.infrastructure.engine;

import com.agentlab.coach.domain.memory.MemoryDecision;
import com.agentlab.coach.domain.memory.Proposal;
import com.agentlab.coach.domain.session.CoachReply;
import com.agentlab.coach.domain.session.HeldSession;
import com.agentlab.coach.domain.session.Learner;
import com.agentlab.coach.domain.session.Summary;
import com.agentlab.coach.domain.turn.FinalReply;
import com.agentlab.coach.domain.turn.GivenConcepts;
import com.agentlab.coach.domain.turn.ReplyValidator;
import com.agentlab.coach.domain.turn.TurnRun;
import com.agentlab.platform.answer.FinalAnswerCallback;
import com.agentlab.platform.answer.RunAnswer;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.model.ToolContext;

final class TurnRunContext {

  private static final String KEY = "coach-run";

  private final Learner learner;
  private final RunContext run;
  private final GivenConcepts given;
  private final RunAnswer<FinalReply> finalAnswer;
  private volatile int answeredInStep;

  private TurnRunContext(
      Learner learner, RunContext run, GivenConcepts given, ReplyValidator validator) {
    this.learner = learner;
    this.run = run;
    this.given = given;
    this.finalAnswer =
        new RunAnswer<>(run, reply -> validator.problems(reply, given, answeredInStep));
  }

  static TurnRunContext start(
      HeldSession held, RunBudget budget, AuditLog audit, ReplyValidator validator) {
    return new TurnRunContext(
        held.session().learner(),
        RunContext.start(held.runId(), budget, FinalAnswerCallback.NAME, audit),
        new GivenConcepts(held.session().usedConcepts()),
        validator);
  }

  static TurnRunContext from(ToolContext context) {
    return (TurnRunContext) context.getContext().get(KEY);
  }

  Map<String, Object> asToolContext() {
    return Map.of(KEY, this, RunContext.KEY, run, RunAnswer.KEY, finalAnswer);
  }

  Learner learner() {
    return learner;
  }

  RunContext platform() {
    return run;
  }

  RunId id() {
    return run.id();
  }

  void read(String concept) {
    given.add(concept, run.usage().steps());
  }

  void record(FinalReply reply) {
    answeredInStep = run.usage().steps();
    finalAnswer.record(reply);
  }

  TurnRun outcome(@Nullable Summary summary, Function<List<Proposal>, MemoryDecision> memories) {
    var stop = run.stopOutcome();
    if (stop.filter(RunOutcome.GUARD_TRIPPED::equals).isPresent()) {
      return new TurnRun.Stopped(id(), RunOutcome.GUARD_TRIPPED);
    }
    return finalAnswer
        .answer()
        .map(answer -> ended(answer, summary, memories))
        .orElseGet(() -> new TurnRun.Stopped(id(), stop.orElse(RunOutcome.INVALID_ANSWER)));
  }

  private TurnRun ended(
      FinalReply answer,
      @Nullable Summary summary,
      Function<List<Proposal>, MemoryDecision> memories) {
    if (!finalAnswer.problems().isEmpty()) {
      return new TurnRun.Stopped(id(), RunOutcome.INVALID_ANSWER);
    }
    var missingPart = answer.missingPart();
    var reply =
        missingPart == null
            ? CoachReply.answered(Objects.requireNonNull(answer.text()), answer.concepts())
            : CoachReply.outsideTheCourse(missingPart);
    return new TurnRun.Replied(id(), summary, reply, memories.apply(answer.proposals()));
  }
}
