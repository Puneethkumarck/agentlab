package com.agentlab.newsdesk.infrastructure.engine;

import com.agentlab.newsdesk.domain.digest.DigestEngine;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.FinishedRun;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.exceptions.DigestStillRunningException;
import com.agentlab.newsdesk.domain.exceptions.ModelServerException;
import com.agentlab.newsdesk.domain.exceptions.ModelUnavailableException;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.checkpoint.CheckpointStore;
import com.agentlab.platform.checkpoint.KeyHeldException;
import com.agentlab.platform.checkpoint.RunClaim;
import com.agentlab.platform.checkpoint.RunHold;
import com.agentlab.platform.run.PaidUsage;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.telemetry.RunTelemetry;

import com.anthropic.errors.AnthropicException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class WorkflowDigestAdapter implements DigestEngine {

  private final List<DigestWorkflow> workflows;
  private final StageOptionsFactory options;
  private final AuditLog audit;
  private final RunTelemetry telemetry;
  private final CheckpointStore checkpoints;

  @Override
  public FinishedRun digest(NewsDay day, Variant variant, boolean fresh) {
    var workflow = workflowOf(variant);
    var id = RunId.random();
    if (day.items().isEmpty()) {
      var run = RunContext.startWorkflow(id, workflow.budget(day), audit);
      return new FinishedRun(traced(run, workflow, null, () -> new DigestRun.NotFound(id)), null);
    }
    return digest(day, workflow, claim(id, day, workflow, fresh), id);
  }

  private FinishedRun digest(NewsDay day, DigestWorkflow workflow, RunHold hold, RunId id) {
    var earlier = hold.earlierRun().orElse(null);
    var carried = earlier == null ? PaidUsage.NONE : earlier.usage();
    var resumedFrom = earlier == null ? null : earlier.id();
    var budget = earlier == null ? workflow.budget(day) : workflow.resumedBudget(day, earlier);
    var run = RunContext.startWorkflow(id, budget, audit, carried, hold);
    var isResumable = false;
    try {
      var ended = traced(run, workflow, resumedFrom, () -> answer(workflow, run, day));
      isResumable = ended.outcome() == RunOutcome.TIMEOUT;
      return new FinishedRun(ended, resumedFrom);
    } catch (ModelUnavailableException outage) {
      isResumable = true;
      throw outage;
    } finally {
      if (isResumable) {
        hold.release(run.paidUsage());
      } else {
        hold.discard();
      }
    }
  }

  private RunHold claim(RunId id, NewsDay day, DigestWorkflow workflow, boolean fresh) {
    var model = options.modelId();
    var key = RequestKeys.of(day, workflow.variant(), model, workflow.promptVersions());
    try {
      return checkpoints.claim(new RunClaim(key, id, model, workflow.budget(day).timeout(), fresh));
    } catch (KeyHeldException held) {
      throw DigestStillRunningException.on(day.date(), held);
    }
  }

  private DigestRun traced(
      RunContext run,
      DigestWorkflow workflow,
      @Nullable RunId resumedFrom,
      Supplier<DigestRun> answer) {
    var span = telemetry.start(run.id(), options.modelId(), workflow.variant().id());
    var outcome = RunTelemetry.ERROR;
    try {
      if (resumedFrom != null) {
        log.info("run {} resumes run {}", run.id(), resumedFrom);
        span.resumes(resumedFrom);
      }
      var ended = answer.get();
      outcome = ended.outcome().name();
      if (ended instanceof DigestRun.Answered answered && answered.editor() != null) {
        span.tag("newsdesk.editor.passed", Boolean.toString(answered.editor().passed()));
        span.tag("newsdesk.editor.score", Integer.toString(answered.editor().score()));
        span.tag("newsdesk.editor.rewrites", Integer.toString(answered.editor().rewrites()));
      }
      return ended;
    } catch (RuntimeException failure) {
      span.fail(failure);
      throw failure;
    } finally {
      span.finish(run, outcome, workflow.promptVersions());
    }
  }

  private static DigestRun answer(DigestWorkflow workflow, RunContext run, NewsDay day) {
    try {
      return workflow.run(run, day);
    } catch (com.agentlab.platform.advisor.ModelUnavailableException exception) {
      throw ModelUnavailableException.forRun(run.id(), exception);
    } catch (AnthropicException exception) {
      throw ModelServerException.forRun(run.id(), exception);
    }
  }

  private DigestWorkflow workflowOf(Variant variant) {
    return workflows.stream()
        .filter(workflow -> workflow.variant() == variant)
        .findFirst()
        .orElseThrow(() -> new IllegalStateException("No workflow builds " + variant));
  }
}
