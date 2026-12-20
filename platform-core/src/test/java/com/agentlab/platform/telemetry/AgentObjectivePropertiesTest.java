package com.agentlab.platform.telemetry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AgentObjectivePropertiesTest {

  private static final Duration MINUTE = Duration.ofMinutes(1);

  @Test
  void shouldHaveDefaults() {
    // when
    var objective = new AgentObjectiveProperties(null, null);

    // then
    assertThat(objective).isEqualTo(new AgentObjectiveProperties(0.95, MINUTE));
  }

  @ParameterizedTest
  @ValueSource(doubles = {0, -0.1, 1.01, 95})
  void shouldRefuseAShareThatIsNoShare(double success) {
    // when/then
    assertThatIllegalArgumentException()
        .isThrownBy(() -> new AgentObjectiveProperties(success, MINUTE))
        .withMessageContaining("agentlab.objective.success");
  }

  @Test
  void shouldRefuseATimeThatIsNotPositive() {
    // when/then
    assertThatIllegalArgumentException()
        .isThrownBy(() -> new AgentObjectiveProperties(0.95, Duration.ZERO))
        .withMessageContaining("agentlab.objective.p95");
  }
}
