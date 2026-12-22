package com.agentlab.coach.infrastructure.engine;

import com.agentlab.coach.application.config.TurnProperties;
import com.agentlab.coach.domain.session.LearnerMessage;
import com.agentlab.coach.domain.session.StudySession;
import com.agentlab.coach.domain.session.Summary;
import com.agentlab.coach.domain.session.Turn;
import com.agentlab.platform.advisor.ModelUnavailableException;
import com.agentlab.platform.guard.Guardrails;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.stage.StageCaller;
import com.agentlab.platform.stage.StageInput;
import com.agentlab.platform.stage.StageOutput;
import com.agentlab.platform.stage.StageReply;

import com.anthropic.errors.AnthropicException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Optional;

import org.springframework.ai.tokenizer.TokenCountEstimator;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
class SummaryStage {

  private static final int CALL_AND_REPAIR = 2;
  private static final StageOutput<SummaryReply> OUTPUT =
      StageOutput.of("summary", SummaryReply.class, reply -> Summary.problems(reply.summary()));

  private final StageCaller stages;
  private final CoachPrompts prompts;
  private final TokenCountEstimator tokens;
  private final Guardrails guardrails;
  private final TurnProperties properties;

  Optional<Summary> before(RunContext run, StudySession session, LearnerMessage message) {
    var older = session.shownBeforeTheLast(properties.compaction().turnsKept());
    if (older.isEmpty() || !isLong(session) || !guardrails.checkInput(run, message.everything())) {
      return Optional.empty();
    }
    var children = run.children(1, CALL_AND_REPAIR);
    var child = children.start();
    try {
      return child.flatMap(started -> summary(started, run, session, older));
    } finally {
      child.ifPresent(children::end);
    }
  }

  private boolean isLong(StudySession session) {
    return tokens.estimate(prompts.earlierTurns(session)) > properties.compaction().aboveTokens();
  }

  private Optional<Summary> summary(
      RunContext child, RunContext run, StudySession session, List<Turn> older) {
    var input = new StageInput("turns", older.stream().map(Turn::number).toList());
    try {
      return switch (stages.call(child, prompts.summary(session, older), input, OUTPUT)) {
        case StageReply.Valid<SummaryReply>(var reply) ->
            Optional.of(new Summary(reply.summary(), older.getLast().number()));
        case StageReply.Invalid<SummaryReply>(var problems) ->
            withoutSummary(run, String.join("; ", problems));
        case StageReply.Stopped<SummaryReply>(var outcome) -> withoutSummary(run, outcome.name());
      };
    } catch (ModelUnavailableException | AnthropicException failure) {
      return withoutSummary(run, failure.getClass().getSimpleName());
    }
  }

  private static Optional<Summary> withoutSummary(RunContext run, String reason) {
    log.warn("Run {} goes on with every earlier turn, without a summary: {}", run.id(), reason);
    return Optional.empty();
  }
}
