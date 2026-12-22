package com.agentlab.regulation.application.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class SavedRunPropertiesTest {

  @Test
  void shouldRefuseANegativeMargin() {
    // when
    var thrown = catchThrowable(() -> new SavedRunProperties(Duration.ofSeconds(-1)));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("regulation.saved-runs.lease-margin must not be negative: PT-1S");
  }
}
