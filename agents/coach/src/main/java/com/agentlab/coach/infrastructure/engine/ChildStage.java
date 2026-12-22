package com.agentlab.coach.infrastructure.engine;

import com.agentlab.platform.advisor.ModelUnavailableException;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.stage.StageCaller;
import com.agentlab.platform.stage.StageInput;
import com.agentlab.platform.stage.StageOutput;
import com.agentlab.platform.stage.StageReply;
import com.agentlab.platform.telemetry.RunTelemetry;

import com.anthropic.errors.AnthropicException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Optional;

import org.springframework.ai.chat.messages.Message;

@Slf4j
@RequiredArgsConstructor
public class ChildStage {

  private static final int CALL_AND_REPAIR = 2;

  private final StageCaller stages;
  private final RunTelemetry telemetry;
  private final String withoutIt;

  <T> Optional<T> call(
      RunContext run, List<Message> messages, StageInput input, StageOutput<T> output) {
    var children = run.children(1, CALL_AND_REPAIR);
    var child = children.start();
    if (child.isEmpty()) {
      return without(run, run.stopOutcome().map(RunOutcome::name).orElse("no budget"));
    }
    try {
      return call(child.get(), run, messages, input, output);
    } finally {
      children.end(child.get());
    }
  }

  private <T> Optional<T> call(
      RunContext child,
      RunContext run,
      List<Message> messages,
      StageInput input,
      StageOutput<T> output) {
    var span = telemetry.startChild(child);
    var outcome = RunTelemetry.ERROR;
    try {
      var reply = stages.call(child, messages, input, output);
      outcome = outcomeOf(reply).name();
      return switch (reply) {
        case StageReply.Valid<T>(var value) -> Optional.of(value);
        case StageReply.Invalid<T>(var problems) -> without(run, String.join("; ", problems));
        case StageReply.Stopped<T>(var stop) -> without(run, stop.name());
      };
    } catch (ModelUnavailableException | AnthropicException failure) {
      span.fail(failure);
      return without(run, failure.getClass().getSimpleName());
    } finally {
      span.finish(outcome);
    }
  }

  private static <T> RunOutcome outcomeOf(StageReply<T> reply) {
    return switch (reply) {
      case StageReply.Valid<T> valid -> RunOutcome.ANSWERED;
      case StageReply.Invalid<T> invalid -> RunOutcome.INVALID_ANSWER;
      case StageReply.Stopped<T>(var stop) -> stop;
    };
  }

  private <T> Optional<T> without(RunContext run, String reason) {
    log.warn("Run {} goes on {}: {}", run.id(), withoutIt, reason);
    return Optional.empty();
  }
}
