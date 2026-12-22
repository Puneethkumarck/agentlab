package com.agentlab.coach.infrastructure.engine;

import com.agentlab.coach.application.config.MarkingProperties;
import com.agentlab.coach.domain.course.Question;
import com.agentlab.coach.domain.exceptions.ModelServerException;
import com.agentlab.coach.domain.exceptions.ModelUnavailableException;
import com.agentlab.coach.domain.review.AnswerMarker;
import com.agentlab.coach.domain.review.MarkedAnswer;
import com.agentlab.coach.domain.review.MarkingRun;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.guard.Guardrails;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.stage.StageCaller;
import com.agentlab.platform.stage.StageInput;
import com.agentlab.platform.stage.StageOutput;
import com.agentlab.platform.stage.StageReply;
import com.agentlab.platform.telemetry.RunTelemetry;

import com.anthropic.errors.AnthropicException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.stream.IntStream;

import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MarkingAdapter implements AnswerMarker {

  private final StageCaller markingCall;
  private final CoachPrompts prompts;
  private final ModelOptionsFactory options;
  private final MarkingProperties properties;
  private final Guardrails guardrails;
  private final AuditLog audit;
  private final RunTelemetry telemetry;

  @Override
  public MarkingRun mark(Question question, String answer) {
    var run = RunContext.startWorkflow(RunId.random(), properties.run().budget(), audit);
    var span = telemetry.start(run.id(), options.modelId());
    var outcome = RunTelemetry.ERROR;
    try {
      var result = mark(run, question, answer);
      outcome = result.outcome().name();
      return result;
    } catch (RuntimeException failure) {
      span.fail(failure);
      throw failure;
    } finally {
      span.finish(run, outcome, prompts.markingVersion());
    }
  }

  private MarkingRun mark(RunContext run, Question question, String answer) {
    if (!guardrails.checkInput(run, answer)) {
      return new MarkingRun.Stopped(run.id(), RunOutcome.GUARD_TRIPPED);
    }
    return switch (call(run, question, answer)) {
      case StageReply.Valid<MarkingReply>(var reply) ->
          new MarkingRun.Marked(run.id(), MarkedAnswer.of(question, answer, reply.marks()));
      case StageReply.Invalid<MarkingReply>(var problems) -> {
        log.warn("Run {} marked nothing: {}", run.id(), String.join("; ", problems));
        yield new MarkingRun.Stopped(run.id(), RunOutcome.INVALID_ANSWER);
      }
      case StageReply.Stopped<MarkingReply>(var stop) -> new MarkingRun.Stopped(run.id(), stop);
    };
  }

  private StageReply<MarkingReply> call(RunContext run, Question question, String answer) {
    var numbers = IntStream.rangeClosed(1, question.keyPoints().size()).boxed().toList();
    var output =
        StageOutput.of(
            "marking",
            MarkingReply.class,
            reply -> MarkedAnswer.problems(question, answer, reply.marks()));
    try {
      return markingCall.call(
          run, prompts.marking(question, answer), new StageInput("key-points", numbers), output);
    } catch (com.agentlab.platform.advisor.ModelUnavailableException exception) {
      throw ModelUnavailableException.forRun(run.id(), exception);
    } catch (AnthropicException exception) {
      throw ModelServerException.forRun(run.id(), exception);
    }
  }
}
