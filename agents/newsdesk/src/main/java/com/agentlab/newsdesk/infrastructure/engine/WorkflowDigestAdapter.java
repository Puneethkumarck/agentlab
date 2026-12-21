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
import com.agentlab.platform.checkpoint.CheckpointKey;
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
import java.util.Optional;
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
  private final StoredDigests storedDigests;

  @Override
  public FinishedRun digest(NewsDay day, Variant variant, boolean fresh) {
    var workflow = workflowOf(variant);
    var key = RequestKeys.of(day, variant, options.modelId(), workflow.promptVersions());
    return stored(key, day, variant, fresh).orElseGet(() -> build(key, day, workflow, fresh));
  }

  private Optional<FinishedRun> stored(
      CheckpointKey key, NewsDay day, Variant variant, boolean fresh) {
    return fresh ? Optional.empty() : storedDigests.find(key, day, variant);
  }

  private FinishedRun build(
      CheckpointKey key, NewsDay day, DigestWorkflow workflow, boolean fresh) {
    var id = RunId.random();
    if (day.items().isEmpty()) {
      var run = RunContext.startWorkflow(id, workflow.budget(day), audit);
      var ended = traced(run, workflow, null, () -> new DigestRun.NotFound(id));
      storedDigests.keep(key, run, ended);
      return new FinishedRun(ended, null);
    }
    var timeout = workflow.budget(day).timeout();
    var claim = new RunClaim(key, id, options.modelId(), timeout, fresh);
    return build(day, workflow, claim, hold(day, claim));
  }

  private FinishedRun build(NewsDay day, DigestWorkflow workflow, RunClaim claim, RunHold hold) {
    var earlier = hold.earlierRun().orElse(null);
    var carried = earlier == null ? PaidUsage.NONE : earlier.usage();
    var resumedFrom = earlier == null ? null : earlier.id();
    var budget = earlier == null ? workflow.budget(day) : workflow.resumedBudget(day, earlier);
    var run = RunContext.startWorkflow(claim.runId(), budget, audit, carried, hold);
    var isResumable = true;
    try {
      var byATwin = stored(claim.key(), day, workflow.variant(), claim.fresh());
      isResumable = false;
      if (byATwin.isPresent()) {
        return byATwin.get();
      }
      var ended = traced(run, workflow, resumedFrom, () -> answer(workflow, run, day));
      isResumable = ended.outcome() == RunOutcome.TIMEOUT;
      storedDigests.keep(claim.key(), run, ended);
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

  private RunHold hold(NewsDay day, RunClaim claim) {
    try {
      return checkpoints.claim(claim);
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
