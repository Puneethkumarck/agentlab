package com.agentlab.coach.infrastructure.engine;

import com.agentlab.coach.application.config.TurnProperties;
import com.agentlab.coach.domain.session.LearnerMessage;
import com.agentlab.coach.domain.session.StudySession;
import com.agentlab.coach.domain.session.Summary;
import com.agentlab.coach.domain.session.Turn;
import com.agentlab.platform.guard.Guardrails;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.stage.StageInput;
import com.agentlab.platform.stage.StageOutput;

import lombok.RequiredArgsConstructor;

import java.util.Optional;

import org.springframework.ai.tokenizer.TokenCountEstimator;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class SummaryStage {

  private static final StageOutput<SummaryReply> OUTPUT =
      StageOutput.of("summary", SummaryReply.class, reply -> Summary.problems(reply.summary()));

  private final ChildStage summaryCall;
  private final CoachPrompts prompts;
  private final TokenCountEstimator tokens;
  private final Guardrails guardrails;
  private final TurnProperties properties;

  Optional<Summary> before(RunContext run, StudySession session, LearnerMessage message) {
    var older = session.shownBeforeTheLast(properties.compaction().turnsKept());
    if (older.isEmpty() || !isLong(session) || !guardrails.checkInput(run, message.everything())) {
      return Optional.empty();
    }
    var input = new StageInput("turns", older.stream().map(Turn::number).toList());
    return summaryCall
        .call(run, prompts.summary(session, older), input, OUTPUT)
        .map(written -> new Summary(written.summary(), older.getLast().number()));
  }

  private boolean isLong(StudySession session) {
    return tokens.estimate(prompts.earlierTurns(session)) > properties.compaction().aboveTokens();
  }
}
