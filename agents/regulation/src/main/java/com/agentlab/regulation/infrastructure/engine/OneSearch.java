package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.platform.guard.Guardrails;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.stage.StageCaller;
import com.agentlab.platform.stage.StageInput;
import com.agentlab.platform.stage.StageOutput;
import com.agentlab.platform.stage.StageReply;
import com.agentlab.regulation.application.config.AnswerProperties;
import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.FirstSearch;
import com.agentlab.regulation.infrastructure.engine.mapper.ToolMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.stream.IntStream;

import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
class OneSearch {

  private static final String STAGE = "answer";

  private final Guardrails guardrails;
  private final FirstSearch search;
  private final StageCaller stages;
  private final RegulationPrompts prompts;
  private final ToolMapper mapper;
  private final AnswerProperties properties;

  AnswerRun answer(AnswerRunContext run) {
    if (!guardrails.checkInput(run.platform(), run.question().text())) {
      return run.stopped(RunOutcome.GUARD_TRIPPED);
    }
    var found = search.search(run.question(), properties.oneSearch().provisions(), run.given());
    var messages =
        List.<Message>of(
            new SystemMessage(prompts.system()),
            new UserMessage(prompts.user(run.question(), run.acts(), found)));
    var input =
        new StageInput("provisions", IntStream.rangeClosed(1, found.size()).boxed().toList());
    var output =
        StageOutput.of(
            STAGE,
            FinalAnswerArguments.class,
            reply -> {
              run.record(mapper.toDomain(reply));
              return run.problems();
            });
    return switch (stages.call(run.platform(), messages, input, output)) {
      case StageReply.Valid<FinalAnswerArguments> valid -> run.outcome();
      case StageReply.Invalid<FinalAnswerArguments>(var problems) -> {
        log.info("run {} answer still invalid: {} problems", run.id(), problems.size());
        yield run.stopped(RunOutcome.INVALID_ANSWER);
      }
      case StageReply.Stopped<FinalAnswerArguments>(var stop) -> run.stopped(stop);
    };
  }
}
