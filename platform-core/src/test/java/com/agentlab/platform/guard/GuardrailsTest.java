package com.agentlab.platform.guard;

import static com.agentlab.platform.guard.GuardFixtures.decision;
import static com.agentlab.platform.guard.GuardFixtures.guardrails;
import static com.agentlab.platform.run.RunFixtures.run;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.audit.AuditEvent;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.audit.GuardStage;
import com.agentlab.platform.audit.GuardVerdict;
import com.agentlab.platform.guard.GuardFixtures.FailingGuard;
import com.agentlab.platform.guard.GuardFixtures.HangingGuard;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunOutcome;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class GuardrailsTest {

  private static final Duration TIMEOUT = Duration.ofMillis(200);

  private final List<AuditEvent> events = new CopyOnWriteArrayList<>();
  private final AuditLog audit = events::add;
  private final RunContext run = run(audit);
  private Guardrails guardrails = guardrails(List.of(), TIMEOUT, audit);

  @AfterEach
  void close() {
    guardrails.close();
  }

  @Test
  void shouldPassAndAuditEveryGuard() {
    // given
    guardrails = guardrails(List.of(new InjectionMarkerGuard(), new PiiGuard()), TIMEOUT, audit);

    // when
    var passed = guardrails.checkInput(run, "What is 100 NOK in EUR?");

    // then
    assertThat(passed).isTrue();
    assertThat(run.stopOutcome()).isEmpty();
    assertThat(events)
        .containsExactly(
            decision(run.id().toString(), GuardStage.INPUT, "injection", GuardVerdict.PASSED, null),
            decision(run.id().toString(), GuardStage.INPUT, "pii", GuardVerdict.PASSED, null));
  }

  @Test
  void shouldRefuseTripRunAndStopAtFirstRefusal() {
    // given
    guardrails = guardrails(List.of(new PiiGuard(), new InjectionMarkerGuard()), TIMEOUT, audit);

    // when
    var passed = guardrails.checkOutput(run, "Write to jane@example.com");

    // then
    assertThat(passed).isFalse();
    assertThat(run.stopOutcome()).contains(RunOutcome.GUARD_TRIPPED);
    assertThat(events)
        .usingRecursiveFieldByFieldElementComparatorIgnoringFields("elapsedMillis")
        .containsExactly(
            decision(run.id().toString(), GuardStage.OUTPUT, "pii", GuardVerdict.REFUSED, "email"),
            new AuditEvent.RunStopped(run.id().toString(), RunOutcome.GUARD_TRIPPED, 0, 0, 0));
  }

  @Test
  void shouldAuditAChildRunsDecisionUnderTheRunItAnswersFor() {
    // given
    guardrails = guardrails(List.of(new PiiGuard()), TIMEOUT, audit);
    var child = run.children(1, 2).start().orElseThrow();

    // when
    guardrails.checkOutput(child, "Write to jane@example.com");

    // then
    assertThat(run.stopOutcome()).isEmpty();
    assertThat(events)
        .usingRecursiveFieldByFieldElementComparatorIgnoringFields("elapsedMillis")
        .containsExactly(
            decision(run.id().toString(), GuardStage.OUTPUT, "pii", GuardVerdict.REFUSED, "email"),
            new AuditEvent.RunStopped(child.id().toString(), RunOutcome.GUARD_TRIPPED, 0, 0, 0));
  }

  @Test
  void shouldFailClosedWhenGuardThrows() {
    // given
    guardrails = guardrails(List.of(new FailingGuard()), TIMEOUT, audit);

    // when
    var passed = guardrails.checkInput(run, "What is 100 NOK in EUR?");

    // then
    assertThat(passed).isFalse();
    assertThat(run.stopOutcome()).contains(RunOutcome.GUARD_TRIPPED);
    assertThat(events.getFirst())
        .isEqualTo(
            decision(run.id().toString(), GuardStage.INPUT, "failing", GuardVerdict.FAILED, null));
  }

  @Test
  void shouldFailClosedWhenGuardOutlastsTimeout() {
    // given
    guardrails = guardrails(List.of(new HangingGuard()), TIMEOUT, audit);

    // when
    var passed = guardrails.checkOutput(run, "answer");

    // then
    assertThat(passed).isFalse();
    assertThat(run.stopOutcome()).contains(RunOutcome.GUARD_TRIPPED);
    assertThat(events.getFirst())
        .isEqualTo(
            decision(run.id().toString(), GuardStage.OUTPUT, "hanging", GuardVerdict.FAILED, null));
  }

  @Test
  void shouldRefuseATextOfTheAgentWithoutStoppingTheRun() {
    // given
    guardrails = guardrails(List.of(new InjectionMarkerGuard(), new PiiGuard()), TIMEOUT, audit);

    // when
    var passed = guardrails.passesOutput(run, "Write to jane@example.com");

    // then
    assertThat(passed).isFalse();
    assertThat(run.stopOutcome()).isEmpty();
    assertThat(events)
        .containsExactly(
            decision(
                run.id().toString(), GuardStage.OUTPUT, "injection", GuardVerdict.PASSED, null),
            decision(run.id().toString(), GuardStage.OUTPUT, "pii", GuardVerdict.REFUSED, "email"));
  }

  @Test
  void shouldNotPassATextWhenAGuardFails() {
    // given
    guardrails = guardrails(List.of(new FailingGuard()), TIMEOUT, audit);

    // when
    var passed = guardrails.passesOutput(run, "I study in the evenings");

    // then
    assertThat(passed).isFalse();
    assertThat(run.stopOutcome()).isEmpty();
  }
}
