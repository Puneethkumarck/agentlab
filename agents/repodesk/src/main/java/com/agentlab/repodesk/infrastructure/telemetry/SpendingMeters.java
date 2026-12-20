package com.agentlab.repodesk.infrastructure.telemetry;

import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.spending.SpendingRepository;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SpendingMeters implements MeterBinder {

  static final String TODAY = "agentlab.spending.today";
  static final String CAP = "agentlab.spending.cap";
  private static final String UNIT = "usd";

  private final SpendingRepository spending;
  private final RepodeskProperties properties;
  private final Clock clock;

  @Override
  public void bindTo(MeterRegistry meters) {
    Gauge.builder(TODAY, () -> spending.spentOn(today()))
        .description("Spent on models this UTC day")
        .baseUnit(UNIT)
        .register(meters);
    Gauge.builder(CAP, () -> properties.spending().dailyCap())
        .description("The daily cap")
        .baseUnit(UNIT)
        .register(meters);
  }

  private LocalDate today() {
    return LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
  }
}
