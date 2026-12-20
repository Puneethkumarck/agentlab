package com.agentlab.platform.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.observation.Observation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.server.observation.ServerRequestObservationContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class HealthCheckObservationPredicateTest {

  private final HealthCheckObservationPredicate predicate =
      new HealthCheckObservationPredicate("/actuator");

  @ParameterizedTest
  @ValueSource(strings = {"/actuator/health", "/actuator/health/readiness"})
  void shouldNotObserveAHealthCheck(String path) {
    // given
    var request =
        new ServerRequestObservationContext(
            new MockHttpServletRequest("GET", path), new MockHttpServletResponse());

    // when
    var observed = predicate.test("http.server.requests", request);

    // then
    assertThat(observed).isFalse();
  }

  @ParameterizedTest
  @ValueSource(strings = {"/actuator/healthy", "/actuator/disliked", "/health", "/api/v1/research"})
  void shouldObserveAnotherRequest(String path) {
    // given
    var request =
        new ServerRequestObservationContext(
            new MockHttpServletRequest("GET", path), new MockHttpServletResponse());

    // when
    var observed = predicate.test("http.server.requests", request);

    // then
    assertThat(observed).isTrue();
  }

  @Test
  void shouldObserveWhatIsNotARequest() {
    // when
    var observed = predicate.test("agentlab.run", new Observation.Context());

    // then
    assertThat(observed).isTrue();
  }
}
