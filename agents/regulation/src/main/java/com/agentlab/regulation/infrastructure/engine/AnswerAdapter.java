package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.telemetry.RunTelemetry;
import com.agentlab.regulation.application.config.AnswerProperties;
import com.agentlab.regulation.application.config.AnswerProperties.Variant;
import com.agentlab.regulation.application.config.SavedRunProperties;
import com.agentlab.regulation.domain.answer.AnswerEngine;
import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.AnswerValidator;
import com.agentlab.regulation.domain.answer.Branch;
import com.agentlab.regulation.domain.answer.CitableActs;
import com.agentlab.regulation.domain.answer.Question;
import com.agentlab.regulation.domain.answer.RunHold;
import com.agentlab.regulation.domain.answer.SavedRun;
import com.agentlab.regulation.domain.answer.SavedRunId;
import com.agentlab.regulation.domain.answer.SavedRunRepository;
import com.agentlab.regulation.domain.corpus.HeldAct;
import com.agentlab.regulation.domain.exceptions.ModelServerException;
import com.agentlab.regulation.domain.exceptions.ModelUnavailableException;
import com.agentlab.regulation.domain.search.ProvisionLookup;

import com.anthropic.errors.AnthropicException;
import lombok.RequiredArgsConstructor;

import java.util.function.Function;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AnswerAdapter implements AnswerEngine {

  private final ToolLoop toolLoop;
  private final LangGraphLoop langGraphLoop;
  private final OneSearch oneSearch;
  private final RunVersions versions;
  private final RegulationPrompts prompts;
  private final ModelOptionsFactory options;
  private final ProvisionLookup lookup;
  private final AnswerValidator validator;
  private final AnswerProperties properties;
  private final SavedRunProperties savedRunProperties;
  private final SavedRunRepository savedRuns;
  private final AuditLog audit;
  private final RunTelemetry telemetry;

  @Override
  public boolean savesRuns() {
    return properties.variant() == Variant.LANGGRAPH;
  }

  @Override
  public String versions() {
    return versions.inUse();
  }

  @Override
  public AnswerRun answer(Question question, @Nullable SavedRunId savedRunId) {
    return switch (properties.variant()) {
      case ONE_SEARCH ->
          answer(
              AnswerRunContext.startWorkflow(question, acts(), budget(), audit, validator),
              oneSearch::answer);
      case SEARCH, GRAPH -> answer(startLoop(question), toolLoop::answer);
      case LANGGRAPH -> {
        var run = startLoop(question);
        var id = savedRunId == null ? new SavedRunId(run.id().toString()) : savedRunId;
        yield holding(id, hold -> answerAndSave(run, hold));
      }
    };
  }

  @Override
  public AnswerRun goOn(Question question, SavedRunId savedRunId) {
    return holding(savedRunId, hold -> goOn(question, hold));
  }

  private AnswerRun goOn(Question question, RunHold hold) {
    savedRuns.takeOver(SavedRun.begun(hold.id(), question, versions.inUse()), hold);
    return goOnFromTheLastStep(question, hold);
  }

  @Override
  public AnswerRun branch(Question question, Branch branch) {
    var runId = RunId.random();
    var start = langGraphLoop.startOf(branch, runId);
    return holding(
        new SavedRunId(runId.toString()),
        hold -> {
          savedRuns.begin(
              SavedRun.begun(hold.id(), question, versions.inUse()).from(branch.from()), hold);
          langGraphLoop.save(start, hold);
          return goOnFromTheLastStep(question, hold);
        });
  }

  private AnswerRun goOnFromTheLastStep(Question question, RunHold hold) {
    return langGraphLoop
        .progressOf(hold.id())
        .map(before ->
            AnswerRunContext.goOn(
                before, question, acts(), budget(), audit, validator, lookup::text))
        .map(run -> answer(run, goingOn -> langGraphLoop.goOn(goingOn, hold)))
        .orElseGet(() -> answerAndSave(startLoop(question), hold));
  }

  private AnswerRun answerAndSave(AnswerRunContext run, RunHold hold) {
    var saved = SavedRun.begun(hold.id(), run.question(), versions.inUse());
    return answer(run, started -> langGraphLoop.answer(started, saved, hold));
  }

  private AnswerRun holding(SavedRunId id, Function<RunHold, AnswerRun> way) {
    var hold = RunHold.on(id, budget().timeout().plus(savedRunProperties.leaseMargin()));
    try {
      return way.apply(hold);
    } finally {
      savedRuns.free(hold);
    }
  }

  private AnswerRunContext startLoop(Question question) {
    return AnswerRunContext.startLoop(question, acts(), budget(), audit, validator);
  }

  private CitableActs acts() {
    return new CitableActs(lookup.heldActs().stream().map(HeldAct::details).toList());
  }

  private RunBudget budget() {
    return properties.run().budget();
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
