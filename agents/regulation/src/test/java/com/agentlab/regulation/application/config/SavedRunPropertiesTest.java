package com.agentlab.regulation.application.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SavedRunPropertiesTest {

  private static final Duration MARGIN = Duration.ofMinutes(2);

  @Test
  void shouldRefuseANegativeMargin() {
    // when
    var thrown = catchThrowable(() -> new SavedRunProperties(30, Duration.ofSeconds(-1)));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("regulation.saved-runs.lease-margin must not be negative: PT-1S");
  }

  @ParameterizedTest
  @ValueSource(ints = {-1, 0, 3_651})
  void shouldRefuseANumberOfDaysThatMakesNoSense(int days) {
    // when
    var thrown = catchThrowable(() -> new SavedRunProperties(days, MARGIN));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("regulation.saved-runs.keep-days must be from 1 to 3650: " + days);
  }

  @ParameterizedTest
  @ValueSource(ints = {1, 3_650})
  void shouldAcceptTheOutermostNumbersOfDays(int days) {
    // when
    var properties = new SavedRunProperties(days, MARGIN);

    // then
    assertThat(properties.keepDays()).isEqualTo(days);
  }
}
