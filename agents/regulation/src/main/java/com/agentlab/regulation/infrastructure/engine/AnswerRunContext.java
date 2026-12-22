package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.platform.answer.FinalAnswerCallback;
import com.agentlab.platform.answer.RunAnswer;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.AnswerValidator;
import com.agentlab.regulation.domain.answer.Asking;
import com.agentlab.regulation.domain.answer.CitableActs;
import com.agentlab.regulation.domain.answer.FinalAnswer;
import com.agentlab.regulation.domain.answer.GivenProvisions;
import com.agentlab.regulation.domain.answer.LookupSizes;
import com.agentlab.regulation.domain.answer.Question;

import java.util.Map;
import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.model.ToolContext;

final class AnswerRunContext {

  private static final String KEY = "regulation-run";

  private final RunContext run;
  private final Question question;
  private final CitableActs acts;
  private final GivenProvisions given = new GivenProvisions();
  private final RunAnswer<FinalAnswer> finalAnswer;
  private volatile int answeredInStep;

  private AnswerRunContext(
      RunContext run, Question question, CitableActs acts, AnswerValidator validator) {
    this.run = run;
    this.question = question;
    this.acts = acts;
    this.finalAnswer =
        new RunAnswer<>(run, answer -> validator.problems(answer, given, answeredInStep));
  }

  static AnswerRunContext start(
      Question question,
      CitableActs acts,
      RunBudget budget,
      AuditLog audit,
      AnswerValidator validator) {
    return new AnswerRunContext(
        RunContext.start(RunId.random(), budget, FinalAnswerCallback.NAME, audit),
        question,
        acts,
        validator);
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

  Question question() {
    return question;
  }

  CitableActs acts() {
    return acts;
  }

  GivenProvisions given() {
    return given;
  }

  Asking asking(LookupSizes sizes) {
    return new Asking(question, given, step(), sizes);
  }

  int step() {
    return run.usage().steps();
  }

  void record(FinalAnswer answer) {
    answeredInStep = step();
    finalAnswer.record(answer);
  }

  AnswerRun outcome() {
    var stop = run.stopOutcome();
    if (stop.filter(RunOutcome.GUARD_TRIPPED::equals).isPresent()) {
      return new AnswerRun.Stopped(id(), RunOutcome.GUARD_TRIPPED);
    }
    return finalAnswer
        .answer()
        .map(this::ended)
        .orElseGet(() -> new AnswerRun.Stopped(id(), stop.orElse(RunOutcome.INVALID_ANSWER)));
  }

  private AnswerRun ended(FinalAnswer answer) {
    if (!finalAnswer.problems().isEmpty()) {
      return new AnswerRun.Stopped(id(), RunOutcome.INVALID_ANSWER);
    }
    var missingPart = answer.missingPart();
    return missingPart == null
        ? acts.answered(id(), answer, given, answeredInStep)
        : new AnswerRun.NotFound(id(), missingPart, outsideAct(answer));
  }

  private @Nullable String outsideAct(FinalAnswer answer) {
    return Optional.ofNullable(answer.outsideAct()).flatMap(given::outsideAct).orElse(null);
  }
}
