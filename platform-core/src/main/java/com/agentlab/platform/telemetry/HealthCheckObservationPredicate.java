package com.agentlab.platform.telemetry;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationPredicate;

import org.springframework.http.server.observation.ServerRequestObservationContext;

public class HealthCheckObservationPredicate implements ObservationPredicate {

  private final String health;

  public HealthCheckObservationPredicate(String actuatorPath) {
    health = actuatorPath + "/health";
  }

  @Override
  public boolean test(String name, Observation.Context context) {
    if (!(context instanceof ServerRequestObservationContext request)) {
      return true;
    }
    var path = request.getCarrier().getRequestURI();
    return !path.equals(health) && !path.startsWith(health + "/");
  }
}
