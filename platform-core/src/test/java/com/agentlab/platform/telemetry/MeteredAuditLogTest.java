package com.agentlab.platform.telemetry;

import static com.agentlab.platform.guard.GuardFixtures.decision;
import static com.agentlab.platform.telemetry.TelemetryFixtures.guardTrips;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.audit.AuditEvent;
import com.agentlab.platform.audit.GuardStage;
import com.agentlab.platform.audit.GuardVerdict;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class MeteredAuditLogTest {

  private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
  private final List<AuditEvent> written = new ArrayList<>();
  private final MeteredAuditLog audit = new MeteredAuditLog(written::add, "research", meters);

  @Test
  void shouldCountRefusedAndFailedGuardDecisionsAsTripsAndPassOnEveryEvent() {
    // given
    audit.record(decision("run-1", GuardStage.INPUT, "pii", GuardVerdict.PASSED, "email"));
    audit.record(decision("run-1", GuardStage.INPUT, "pii", GuardVerdict.REFUSED, "email"));

    // when
    audit.record(decision("run-1", GuardStage.INPUT, "pii", GuardVerdict.FAILED, "email"));

    // then
    assertThat(written).hasSize(3);
    assertThat(guardTrips(meters, "research", "pii", GuardStage.INPUT, GuardVerdict.REFUSED))
        .isEqualTo(1);
    assertThat(guardTrips(meters, "research", "pii", GuardStage.INPUT, GuardVerdict.FAILED))
        .isEqualTo(1);
    assertThat(meters.find("agentlab.guard.trips").tag("verdict", "PASSED").counter()).isNull();
  }
}
