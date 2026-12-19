package com.agentlab.newsdesk.infrastructure.engine;

import com.agentlab.newsdesk.domain.digest.DigestEngine;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.exceptions.ModelServerException;
import com.agentlab.newsdesk.domain.exceptions.ModelUnavailableException;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.telemetry.RunTelemetry;

import com.anthropic.errors.AnthropicException;
import lombok.RequiredArgsConstructor;

import java.util.List;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WorkflowDigestAdapter implements DigestEngine {

  private final List<DigestWorkflow> workflows;
  private final StageOptionsFactory options;
  private final AuditLog audit;
  private final RunTelemetry telemetry;

  @Override
  public DigestRun digest(NewsDay day, Variant variant) {
    var workflow = workflowOf(variant);
    var run = RunContext.startWorkflow(RunId.random(), workflow.budget(day), audit);
    var span = telemetry.start(run.id(), options.modelId(), variant.id());
    var outcome = RunTelemetry.ERROR;
    try {
      var result =
          day.items().isEmpty() ? new DigestRun.NotFound(run.id()) : answer(workflow, run, day);
      outcome = result.outcome().name();
      return result;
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
