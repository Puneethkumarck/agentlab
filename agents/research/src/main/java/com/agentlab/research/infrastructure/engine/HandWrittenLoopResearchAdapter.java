package com.agentlab.research.infrastructure.engine;

import com.agentlab.platform.advisor.GuardAdvisor;
import com.agentlab.platform.advisor.ModelReplies;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.guard.Guardrails;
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
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.client.AdvisorParams;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallLimitExceededException;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

@Slf4j
@Component
@RequiredArgsConstructor
public class HandWrittenLoopResearchAdapter implements ResearchEngine {

  private static final String REMINDER =
      RepairingToolCallingManager.error(
          FinalAnswerReminderAdvisor.NO_FINAL_ANSWER, FinalAnswerReminderAdvisor.FIX);

  private final ChatClient chatClient;
  private final ResearchPrompts prompts;
  private final ModelOptionsFactory options;
  private final ExchangeRateTool exchangeRateTool;
  private final WikipediaTools wikipediaTools;
  private final WeatherTool weatherTool;
  private final FinalAnswerTool finalAnswerTool;
  private final ToolCallingManager toolCallingManager;
  private final ReportValidator validator;
  private final ResearchProperties properties;
  private final Guardrails guardrails;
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
    var tools =
        new ArrayList<>(List.of(ToolCallbacks.from(exchangeRateTool, wikipediaTools, weatherTool)));
    tools.add(finalAnswerTool.callback());
    var chatOptions =
        options.forResearch().toolCallbacks(tools).toolContext(run.asToolContext()).build();
    List<Message> messages =
        new ArrayList<>(
            List.of(new SystemMessage(rendered.system()), new UserMessage(rendered.user())));
    if (!guardrails.checkInput(run.platform(), question.text())) {
      return run.outcome(validator);
    }
    try {
      while (run.platform().beforeModelCall().isEmpty()) {
        var prompt = new Prompt(messages, chatOptions);
        var reply =
            chatClient
                .prompt(prompt)
                .advisors(AdvisorParams.toolCallingAdvisorAutoRegister(false))
                .call()
                .chatResponse();
        var stop =
            ModelReplies.refused(reply)
                ? run.platform().afterRefusal(ModelReplies.tokens(reply))
                : run.platform()
                    .afterModelCall(ModelReplies.tokens(reply), ModelReplies.step(reply));
        if (stop.isPresent()) {
          break;
        }
        if (reply == null
            || !guardrails.checkOutput(
                run.platform(), GuardAdvisor.written(reply, run.platform()))) {
          break;
        }
        if (!reply.hasToolCalls()) {
          if (run.finalAnswer().isPresent() || !run.startRepair()) {
            break;
          }
          log.info("run {} reply ended without final_answer, repairing", run.id());
          messages = new ArrayList<>(messages);
          ModelReplies.output(reply).ifPresent(messages::add);
          messages.add(new UserMessage(REMINDER));
          continue;
        }
        var result = runTools(run, prompt, reply);
        if (result == null || result.returnDirect()) {
          break;
        }
        messages = result.conversationHistory();
      }
    } catch (com.agentlab.platform.advisor.ModelUnavailableException exception) {
      throw ModelUnavailableException.forRun(run.id(), exception);
    } catch (AnthropicException
        | OpenAIException
        | RestClientException
        | TransientAiException
        | NonTransientAiException exception) {
      throw ModelServerException.forRun(run.id(), exception);
    }
    run.stopOutcome()
        .ifPresent(stop ->
            log.info("run {} stopped: {} after {}", run.id(), stop, run.platform().usage()));
    return run.outcome(validator);
  }

  private @Nullable ToolExecutionResult runTools(
      ResearchRunContext run, Prompt prompt, ChatResponse reply) {
    try {
      return toolCallingManager.executeToolCalls(prompt, reply);
    } catch (ToolCallLimitExceededException exception) {
      log.info("run {} ended: {}", run.id(), exception.getMessage());
      return null;
    }
  }
}
