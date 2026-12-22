package com.agentlab.coach.infrastructure.engine;

import com.agentlab.coach.application.config.TurnProperties;
import com.agentlab.coach.domain.exceptions.ModelServerException;
import com.agentlab.coach.domain.exceptions.ModelUnavailableException;
import com.agentlab.coach.domain.session.HeldSession;
import com.agentlab.coach.domain.session.LearnerMessage;
import com.agentlab.coach.domain.turn.Remembered;
import com.agentlab.coach.domain.turn.ReplyValidator;
import com.agentlab.coach.domain.turn.TurnEngine;
import com.agentlab.coach.domain.turn.TurnRun;
import com.agentlab.platform.advisor.GuardAdvisor;
import com.agentlab.platform.advisor.RunBudgetAdvisor;
import com.agentlab.platform.answer.FinalAnswerReminder;
import com.agentlab.platform.answer.FinalAnswerReminderAdvisor;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.telemetry.RunTelemetry;
import com.agentlab.platform.tool.AgentTools;

import com.anthropic.errors.AnthropicException;
import lombok.RequiredArgsConstructor;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ToolLoopTurnAdapter implements TurnEngine {

  private static final FinalAnswerReminderAdvisor REMINDER =
      new FinalAnswerReminderAdvisor(new FinalAnswerReminder(CoachToolErrors.FINAL_ANSWER));
  private static final RunBudgetAdvisor RUN_BUDGET = new RunBudgetAdvisor();

  private final ChatClient chatClient;
  private final CoachPrompts prompts;
  private final ModelOptionsFactory options;
  private final CoachTools tools;
  private final SummaryStage summaries;
  private final ProposalStage proposed;
  private final ReplyValidator validator;
  private final TurnProperties properties;
  private final GuardAdvisor guard;
  private final AuditLog audit;
  private final RunTelemetry telemetry;

  @Override
  public TurnRun reply(HeldSession held, Remembered remembered, LearnerMessage message) {
    var run = TurnRunContext.start(held, properties.run().budget(), audit, validator);
    var span = telemetry.start(run.id(), options.modelId());
    var outcome = RunTelemetry.ERROR;
    try {
      var result = reply(run, held, remembered, message);
      outcome = result.outcome().name();
      return result;
    } catch (RuntimeException failure) {
      span.fail(failure);
      throw failure;
    } finally {
      span.finish(run.platform(), outcome, prompts.versions());
    }
  }

  private TurnRun reply(
      TurnRunContext run, HeldSession held, Remembered remembered, LearnerMessage message) {
    var summary = summaries.before(run.platform(), held.session(), message).orElse(null);
    var session = summary == null ? held.session() : held.session().summarisedBy(summary);
    try {
      AgentTools.passTo(chatClient.prompt(), tools.getToolCallbacks())
          .system(prompts.system())
          .user(prompts.user(session, remembered, message))
          .options(options.forAnswers())
          .toolContext(run.asToolContext())
          .advisors(spec ->
              spec.advisors(REMINDER, guard, RUN_BUDGET)
                  .param(GuardAdvisor.INPUT, message.everything()))
          .call()
          .chatResponse();
    } catch (com.agentlab.platform.advisor.ModelUnavailableException exception) {
      throw ModelUnavailableException.forRun(run.id(), exception);
    } catch (AnthropicException exception) {
      throw ModelServerException.forRun(run.id(), exception);
    }
    return run.outcome(
        summary,
        proposals -> proposed.decide(run.platform(), message, remembered.memories(), proposals));
  }
}
