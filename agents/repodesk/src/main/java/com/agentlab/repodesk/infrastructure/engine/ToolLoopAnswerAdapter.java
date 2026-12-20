package com.agentlab.repodesk.infrastructure.engine;

import com.agentlab.platform.advisor.GuardAdvisor;
import com.agentlab.platform.advisor.RunBudgetAdvisor;
import com.agentlab.platform.advisor.RunCostAdvisor;
import com.agentlab.platform.answer.FinalAnswerReminder;
import com.agentlab.platform.answer.FinalAnswerReminderAdvisor;
import com.agentlab.platform.answer.FinishNoticeAdvisor;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.telemetry.PayloadRecorder;
import com.agentlab.platform.telemetry.RunTelemetry;
import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.answer.AnswerEngine;
import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.answer.AnswerValidator;
import com.agentlab.repodesk.domain.answer.Question;
import com.agentlab.repodesk.domain.answer.Source;
import com.agentlab.repodesk.domain.exceptions.ModelServerException;
import com.agentlab.repodesk.domain.exceptions.ModelUnavailableException;

import com.anthropic.errors.AnthropicException;
import io.micrometer.observation.ObservationRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.stream.Collectors;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ToolLoopAnswerAdapter implements AnswerEngine {

  private static final String SOURCES = "agentlab.run.sources";
  private static final String KIND = "agentlab.run.answer_kind";
  private static final FinalAnswerReminderAdvisor REMINDER =
      new FinalAnswerReminderAdvisor(new FinalAnswerReminder(RepodeskToolErrors.FINAL_ANSWER));
  private static final FinishNoticeAdvisor FINISH_NOTICE =
      new FinishNoticeAdvisor(
          "The run is nearly at its limit, so finish now. When what you read holds the whole answer,"
              + " call final_answer with it. When one look-up would complete it and this is not the"
              + " last step, make only that one. Otherwise call final_answer with only notFound, and"
              + " name the part that is missing. Never give a part as if it were the whole answer.");
  private static final RunBudgetAdvisor RUN_BUDGET = new RunBudgetAdvisor();

  private final ChatClient chatClient;
  private final AnswerPrompts prompts;
  private final ModelOptionsFactory options;
  private final RepositoryTools tools;
  private final AnswerValidator validator;
  private final RepodeskProperties properties;
  private final GuardAdvisor guard;
  private final RunCostAdvisor cost;
  private final AuditLog audit;
  private final RunTelemetry telemetry;
  private final ObservationRegistry observations;

  @Override
  public AnswerRun answer(Question question) {
    var run = AnswerRunContext.start(RunId.random(), properties.run().budget(), audit, validator);
    var span = telemetry.start(run.id(), options.modelId());
    var outcome = RunTelemetry.ERROR;
    try {
      var result = answer(run, question);
      outcome = result.outcome().name();
      traceKind(result);
      return result;
    } catch (RuntimeException failure) {
      log.warn("Run {} failed: {}", run.id(), failure.getClass().getSimpleName());
      span.fail(failure);
      throw failure;
    } finally {
      traceSources(run);
      span.finish(run.platform(), outcome, prompts.versions());
    }
  }

  private AnswerRun answer(AnswerRunContext run, Question question) {
    var asked = prompts.user(question);
    try {
      chatClient
          .prompt()
          .system(prompts.system())
          .user(
              spec -> spec.text(asked.text()).metadata(PayloadRecorder.WITHHELD, asked.messages()))
          .options(options.forAnswers())
          .toolCallbacks(tools.getToolCallbacks())
          .toolContext(run.asToolContext())
          .advisors(spec ->
              spec.advisors(REMINDER, FINISH_NOTICE, guard, RUN_BUDGET, cost)
                  .param(GuardAdvisor.INPUT, asked.question()))
          .call()
          .chatResponse();
    } catch (com.agentlab.platform.advisor.ModelUnavailableException exception) {
      throw ModelUnavailableException.forRun(run.id(), exception);
    } catch (AnthropicException exception) {
      throw ModelServerException.forRun(run.id(), exception);
    }
    return run.outcome();
  }

  private void traceKind(AnswerRun result) {
    var observation = observations.getCurrentObservation();
    if (observation != null && result instanceof AnswerRun.Answered answered) {
      observation.highCardinalityKeyValue(KIND, answered.answer().kind().word());
    }
  }

  private void traceSources(AnswerRunContext run) {
    var observation = observations.getCurrentObservation();
    if (observation != null) {
      observation.highCardinalityKeyValue(
          SOURCES, run.sources().all().stream().map(Source::path).collect(Collectors.joining(",")));
    }
  }
}
