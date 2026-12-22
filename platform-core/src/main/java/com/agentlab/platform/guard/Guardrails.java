package com.agentlab.platform.guard;

import com.agentlab.platform.audit.AuditEvent;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.audit.GuardStage;
import com.agentlab.platform.audit.GuardVerdict;
import com.agentlab.platform.run.RunContext;

import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.jspecify.annotations.Nullable;

@Slf4j
public class Guardrails implements AutoCloseable {

  private final List<Guard> input;
  private final List<Guard> output;
  private final Duration timeout;
  private final AuditLog audit;
  private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

  public Guardrails(List<Guard> input, List<Guard> output, Duration timeout, AuditLog audit) {
    this.input = List.copyOf(input);
    this.output = List.copyOf(output);
    this.timeout = timeout;
    this.audit = audit;
  }

  public boolean checkInput(RunContext run, String text) {
    return check(run, GuardStage.INPUT, input, text);
  }

  public boolean checkOutput(RunContext run, String text) {
    return check(run, GuardStage.OUTPUT, output, text);
  }

  public boolean passesOutput(RunContext run, String text) {
    return passes(run, GuardStage.OUTPUT, output, text);
  }

  private boolean check(RunContext run, GuardStage stage, List<Guard> guards, String text) {
    var passed = passes(run, stage, guards, text);
    if (!passed) {
      run.tripGuard();
    }
    return passed;
  }

  private boolean passes(RunContext run, GuardStage stage, List<Guard> guards, String text) {
    var answeredRun = run.parentId().orElse(run.id()).toString();
    for (var guard : guards) {
      var decision = decide(guard, text);
      audit.record(
          new AuditEvent.GuardDecision(
              answeredRun, stage, guard.name(), decision.verdict(), decision.rule()));
      if (decision.verdict() != GuardVerdict.PASSED) {
        log.info(
            "run {} {} guard {} {} rule={}",
            run.id(),
            stage,
            guard.name(),
            decision.verdict(),
            decision.rule());
        return false;
      }
    }
    return true;
  }

  private Decision decide(Guard guard, String text) {
    var future = executor.submit(() -> guard.check(text));
    try {
      Optional<String> rule = future.get(timeout.toNanos(), TimeUnit.NANOSECONDS);
      return rule.map(Decision::refused).orElse(Decision.PASSED);
    } catch (TimeoutException exception) {
      future.cancel(true);
      log.warn("guard {} timed out after {}", guard.name(), timeout);
      return Decision.FAILED;
    } catch (ExecutionException exception) {
      log.warn("guard {} failed", guard.name(), exception.getCause());
      return Decision.FAILED;
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      return Decision.FAILED;
    }
  }

  @Override
  public void close() {
    executor.close();
  }

  private record Decision(GuardVerdict verdict, @Nullable String rule) {

    static final Decision PASSED = new Decision(GuardVerdict.PASSED, null);
    static final Decision FAILED = new Decision(GuardVerdict.FAILED, null);

    static Decision refused(String rule) {
      return new Decision(GuardVerdict.REFUSED, rule);
    }
  }
}
