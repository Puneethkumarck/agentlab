package com.agentlab.platform.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.audit.AuditEvent;
import com.agentlab.platform.audit.GuardStage;
import com.agentlab.platform.audit.GuardVerdict;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

class MeteredAuditLogTest {

  private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
  private final List<AuditEvent> written = new ArrayList<>();
  private final MeteredAuditLog audit = new MeteredAuditLog(written::add, "research", meters);

  @Test
  void shouldCountRefusedAndFailedGuardDecisionsAsTripsAndPassOnEveryEvent() {
    // when
    Stream.of(GuardVerdict.PASSED, GuardVerdict.REFUSED, GuardVerdict.FAILED)
        .forEach(verdict -> audit.record(decision(verdict)));

    // then
    assertThat(written).hasSize(3);
    assertThat(trips(GuardVerdict.REFUSED)).isEqualTo(1);
    assertThat(trips(GuardVerdict.FAILED)).isEqualTo(1);
    assertThat(meters.find("agentlab.guard.trips").tag("verdict", "PASSED").counter()).isNull();
  }

  private static AuditEvent decision(GuardVerdict verdict) {
    return new AuditEvent.GuardDecision("run-1", GuardStage.INPUT, "pii", verdict, "email");
  }

  private double trips(GuardVerdict verdict) {
    return meters
        .counter(
            "agentlab.guard.trips",
            "agent",
            "research",
            "guard",
            "pii",
            "stage",
            "INPUT",
            "verdict",
            verdict.name())
        .count();
  }
}
