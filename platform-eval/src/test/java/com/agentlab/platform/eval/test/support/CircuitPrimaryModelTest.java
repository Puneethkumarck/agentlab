package com.agentlab.platform.eval.test.support;

import static com.agentlab.platform.eval.test.fixtures.RerunFixtures.openFor;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class CircuitPrimaryModelTest {

  private static final Duration LONG = Duration.ofMinutes(1);

  @Test
  void shouldBeReadyAtOnceWhenTheCircuitIsClosed() {
    // given
    var breaker = openFor(LONG);
    breaker.transitionToClosedState();

    // when
    var ready = new CircuitPrimaryModel(breaker).awaitCallPermitted(Duration.ZERO);

    // then
    assertThat(ready).isTrue();
  }

  @Test
  void shouldBeReadyOnceTheOpenTimeIsOverWithoutAnyCall() {
    // given
    var breaker = openFor(Duration.ofMillis(50));

    // when
    var ready = new CircuitPrimaryModel(breaker).awaitCallPermitted(LONG);

    // then
    assertThat(ready).isTrue();
    assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.HALF_OPEN);
  }

  @Test
  void shouldLeaveTheOnlyTrialCallToTheRerun() {
    // given
    var breaker =
        CircuitBreaker.of(
            "primary",
            CircuitBreakerConfig.custom().permittedNumberOfCallsInHalfOpenState(1).build());
    breaker.transitionToOpenState();
    breaker.transitionToHalfOpenState();

    // when
    var ready = new CircuitPrimaryModel(breaker).awaitCallPermitted(Duration.ZERO);

    // then
    assertThat(ready).isTrue();
    assertThat(breaker.tryAcquirePermission()).isTrue();
  }

  @Test
  void shouldGiveUpWhenTheCircuitStaysOpen() {
    // given
    var breaker = openFor(LONG);

    // when
    var ready = new CircuitPrimaryModel(breaker).awaitCallPermitted(Duration.ofMillis(20));

    // then
    assertThat(ready).isFalse();
  }
}
