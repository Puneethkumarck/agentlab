package com.agentlab.research.infrastructure.engine;

import com.agentlab.platform.advisor.GuardAdvisor;
import com.agentlab.platform.advisor.RunBudgetAdvisor;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.telemetry.RunTelemetry;
import com.agentlab.research.application.config.ResearchProperties;
import com.agentlab.research.domain.exceptions.ModelServerException;
import com.agentlab.research.domain.exceptions.ModelUnavailableException;
import com.agentlab.research.domain.question.Question;
import com.agentlab.research.domain.report.ReportValidator;
import com.agentlab.research.domain.research.ResearchEngine;
import com.agentlab.research.domain.research.ResearchRun;

import com.anthropic.errors.AnthropicException;
import com.openai.errors.OpenAIException;
import lombok.RequiredArgsConstructor;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

@Component
@RequiredArgsConstructor
public class FrameworkLoopResearchAdapter implements ResearchEngine {

  private static final FinalAnswerReminderAdvisor REMINDER = new FinalAnswerReminderAdvisor();
  private static final RunBudgetAdvisor RUN_BUDGET = new RunBudgetAdvisor();

  private final ChatClient chatClient;
  private final ResearchPrompts prompts;
  private final ModelOptionsFactory options;
  private final ExchangeRateTool exchangeRateTool;
  private final WikipediaTools wikipediaTools;
  private final WeatherTool weatherTool;
  private final FinalAnswerTool finalAnswerTool;
  private final ReportValidator validator;
  private final ResearchProperties properties;
  private final GuardAdvisor guard;
  private final AuditLog audit;
  private final RunTelemetry telemetry;

  @Override
  public ResearchRun research(Question question) {
    var run = ResearchRunContext.start(RunId.random(), properties.run().budget(), audit);
    var span = telemetry.start(run.id(), properties.model().pinnedId());
    var outcome = RunTelemetry.ERROR;
    try {
      var result = research(run, question);
      outcome = result.outcome().name();
      return result;
    } catch (RuntimeException failure) {
      span.fail(failure);
      throw failure;
    } finally {
      span.finish(run.platform(), outcome, prompts.versions());
    }
  }

  private ResearchRun research(ResearchRunContext run, Question question) {
    var rendered = prompts.render(run.id(), question);
    try {
      chatClient
          .prompt()
          .system(rendered.system())
          .user(rendered.user())
          .options(options.forResearch())
          .tools(exchangeRateTool, wikipediaTools, weatherTool, finalAnswerTool.callback())
          .toolContext(run.asToolContext())
          .advisors(spec ->
              spec.advisors(REMINDER, guard, RUN_BUDGET).param(GuardAdvisor.INPUT, question.text()))
          .call()
          .chatResponse();
    } catch (com.agentlab.platform.advisor.ModelUnavailableException exception) {
      throw ModelUnavailableException.forRun(run.id(), exception);
    } catch (AnthropicException
        | OpenAIException
        | RestClientException
        | TransientAiException
        | NonTransientAiException exception) {
      throw ModelServerException.forRun(run.id(), exception);
    }
    return run.outcome(validator);
  }
}
