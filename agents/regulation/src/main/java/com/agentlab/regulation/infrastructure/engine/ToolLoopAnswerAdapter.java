package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.platform.advisor.GuardAdvisor;
import com.agentlab.platform.advisor.RunBudgetAdvisor;
import com.agentlab.platform.answer.FinalAnswerReminder;
import com.agentlab.platform.answer.FinalAnswerReminderAdvisor;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.telemetry.RunTelemetry;
import com.agentlab.platform.tool.AgentTools;
import com.agentlab.regulation.application.config.AnswerProperties;
import com.agentlab.regulation.domain.answer.AnswerEngine;
import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.AnswerValidator;
import com.agentlab.regulation.domain.answer.CitableActs;
import com.agentlab.regulation.domain.answer.Question;
import com.agentlab.regulation.domain.corpus.HeldAct;
import com.agentlab.regulation.domain.exceptions.ModelServerException;
import com.agentlab.regulation.domain.exceptions.ModelUnavailableException;
import com.agentlab.regulation.domain.search.ProvisionLookup;

import com.anthropic.errors.AnthropicException;
import lombok.RequiredArgsConstructor;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ToolLoopAnswerAdapter implements AnswerEngine {

  private static final FinalAnswerReminderAdvisor REMINDER =
      new FinalAnswerReminderAdvisor(new FinalAnswerReminder(RegulationToolErrors.FINAL_ANSWER));
  private static final RunBudgetAdvisor RUN_BUDGET = new RunBudgetAdvisor();

  private final ChatClient chatClient;
  private final RegulationPrompts prompts;
  private final ModelOptionsFactory options;
  private final RegulationTools tools;
  private final ProvisionLookup lookup;
  private final AnswerValidator validator;
  private final AnswerProperties properties;
  private final GuardAdvisor guard;
  private final AuditLog audit;
  private final RunTelemetry telemetry;

  @Override
  public AnswerRun answer(Question question) {
    var acts = new CitableActs(lookup.heldActs().stream().map(HeldAct::details).toList());
    var run = AnswerRunContext.start(question, acts, properties.run().budget(), audit, validator);
    var span = telemetry.start(run.id(), options.modelId());
    var outcome = RunTelemetry.ERROR;
    try {
      var result = answer(run);
      outcome = result.outcome().name();
      return result;
    } catch (RuntimeException failure) {
      span.fail(failure);
      throw failure;
    } finally {
      span.finish(run.platform(), outcome, prompts.versions());
    }
  }

  private AnswerRun answer(AnswerRunContext run) {
    try {
      AgentTools.passTo(chatClient.prompt(), tools.getToolCallbacks())
          .system(prompts.system())
          .user(prompts.user(run.question(), run.acts()))
          .options(options.forAnswers())
          .toolContext(run.asToolContext())
          .advisors(spec ->
              spec.advisors(REMINDER, guard, RUN_BUDGET)
                  .param(GuardAdvisor.INPUT, run.question().text()))
          .call()
          .chatResponse();
    } catch (com.agentlab.platform.advisor.ModelUnavailableException exception) {
      throw ModelUnavailableException.forRun(run.id(), exception);
    } catch (AnthropicException exception) {
      throw ModelServerException.forRun(run.id(), exception);
    }
    return run.outcome();
  }
}
