package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.telemetry.RunTelemetry;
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

import java.util.function.Function;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AnswerAdapter implements AnswerEngine {

  private final ToolLoop toolLoop;
  private final LangGraphLoop langGraphLoop;
  private final OneSearch oneSearch;
  private final RegulationPrompts prompts;
  private final ModelOptionsFactory options;
  private final ProvisionLookup lookup;
  private final AnswerValidator validator;
  private final AnswerProperties properties;
  private final AuditLog audit;
  private final RunTelemetry telemetry;

  @Override
  public AnswerRun answer(Question question) {
    var acts = new CitableActs(lookup.heldActs().stream().map(HeldAct::details).toList());
    var budget = properties.run().budget();
    return switch (properties.variant()) {
      case ONE_SEARCH ->
          answer(
              AnswerRunContext.startWorkflow(question, acts, budget, audit, validator),
              oneSearch::answer);
      case SEARCH, GRAPH ->
          answer(
              AnswerRunContext.startLoop(question, acts, budget, audit, validator),
              toolLoop::answer);
      case LANGGRAPH ->
          answer(
              AnswerRunContext.startLoop(question, acts, budget, audit, validator),
              langGraphLoop::answer);
    };
  }

  private AnswerRun answer(AnswerRunContext run, Function<AnswerRunContext, AnswerRun> way) {
    var span = telemetry.start(run.id(), options.modelId());
    var outcome = RunTelemetry.ERROR;
    try {
      var result = withKnownFailures(run, way);
      outcome = result.outcome().name();
      return result;
    } catch (RuntimeException failure) {
      span.fail(failure);
      throw failure;
    } finally {
      span.finish(run.platform(), outcome, prompts.versions());
    }
  }

  private static AnswerRun withKnownFailures(
      AnswerRunContext run, Function<AnswerRunContext, AnswerRun> way) {
    try {
      return way.apply(run);
    } catch (com.agentlab.platform.advisor.ModelUnavailableException exception) {
      throw ModelUnavailableException.forRun(run.id(), exception);
    } catch (AnthropicException exception) {
      throw ModelServerException.forRun(run.id(), exception);
    }
  }
}
