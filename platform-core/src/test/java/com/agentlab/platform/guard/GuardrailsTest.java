package com.agentlab.platform.guard;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.audit.AuditEvent;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.audit.GuardStage;
import com.agentlab.platform.audit.GuardVerdict;
import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class GuardrailsTest {

  private static final Duration TIMEOUT = Duration.ofMillis(200);

  private final List<AuditEvent> events = new CopyOnWriteArrayList<>();
  private final AuditLog audit = events::add;
  private final RunContext run =
      RunContext.start(RunId.random(), RunBudget.defaults(), "final_answer", audit);
  private Guardrails guardrails = guardrails(List.of());

  @AfterEach
  void close() {
    guardrails.close();
  }

  @Test
  void shouldPassAndAuditEveryGuard() {
    // given
    guardrails = guardrails(List.of(new InjectionMarkerGuard(), new PiiGuard()));

    // when
    var passed = guardrails.checkInput(run, "What is 100 NOK in EUR?");

    // then
    assertThat(passed).isTrue();
    assertThat(run.stopOutcome()).isEmpty();
    assertThat(events)
        .containsExactly(
            decision(GuardStage.INPUT, "injection", GuardVerdict.PASSED, null),
            decision(GuardStage.INPUT, "pii", GuardVerdict.PASSED, null));
  }

  @Test
  void shouldRefuseTripRunAndStopAtFirstRefusal() {
    // given
    guardrails = guardrails(List.of(new PiiGuard(), new InjectionMarkerGuard()));

    // when
    var passed = guardrails.checkOutput(run, "Write to jane@example.com");

    // then
    assertThat(passed).isFalse();
    assertThat(run.stopOutcome()).contains(RunOutcome.GUARD_TRIPPED);
    assertThat(events)
        .usingRecursiveFieldByFieldElementComparatorIgnoringFields("elapsedMillis")
        .containsExactly(
            decision(GuardStage.OUTPUT, "pii", GuardVerdict.REFUSED, "email"),
            new AuditEvent.RunStopped(run.id().toString(), RunOutcome.GUARD_TRIPPED, 0, 0, 0));
  }

  @Test
  void shouldFailClosedWhenGuardThrows() {
    // given
    guardrails = guardrails(List.of(new FailingGuard()));

    // when
    var passed = guardrails.checkInput(run, "What is 100 NOK in EUR?");

    // then
    assertThat(passed).isFalse();
    assertThat(run.stopOutcome()).contains(RunOutcome.GUARD_TRIPPED);
    assertThat(events.getFirst())
        .isEqualTo(decision(GuardStage.INPUT, "failing", GuardVerdict.FAILED, null));
  }

  @Test
  void shouldFailClosedWhenGuardOutlastsTimeout() {
    // given
    guardrails = guardrails(List.of(new HangingGuard()));

    // when
    var passed = guardrails.checkOutput(run, "answer");

    // then
    assertThat(passed).isFalse();
    assertThat(run.stopOutcome()).contains(RunOutcome.GUARD_TRIPPED);
    assertThat(events.getFirst())
        .isEqualTo(decision(GuardStage.OUTPUT, "hanging", GuardVerdict.FAILED, null));
  }

  private Guardrails guardrails(List<Guard> guards) {
    return new Guardrails(guards, guards, TIMEOUT, audit);
  }

  private AuditEvent decision(GuardStage stage, String guard, GuardVerdict verdict, String rule) {
    return new AuditEvent.GuardDecision(run.id().toString(), stage, guard, verdict, rule);
  }

  private static final class FailingGuard implements Guard {

    @Override
    public String name() {
      return "failing";
    }

    @Override
    public Optional<String> check(String text) {
      throw new IllegalStateException("guard down");
    }
  }

  private static final class HangingGuard implements Guard {

    @Override
    public String name() {
      return "hanging";
    }

    @Override
    public Optional<String> check(String text) {
      try {
        new CountDownLatch(1).await(5, TimeUnit.SECONDS);
      } catch (InterruptedException exception) {
        Thread.currentThread().interrupt();
      }
      return Optional.empty();
    }
  }
}
