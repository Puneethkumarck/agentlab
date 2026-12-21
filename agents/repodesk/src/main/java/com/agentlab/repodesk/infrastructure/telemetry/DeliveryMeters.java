package com.agentlab.repodesk.infrastructure.telemetry;

import com.agentlab.repodesk.domain.channel.DeliveryRepository;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DeliveryMeters implements MeterBinder {

  static final String UNFINISHED = "agentlab.deliveries.unfinished";

  private final DeliveryRepository deliveries;

  @Override
  public void bindTo(MeterRegistry meters) {
    Gauge.builder(UNFINISHED, () -> deliveries.unfinished().size())
        .description("Messages received or being worked on")
        .register(meters);
  }
}
