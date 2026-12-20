package com.agentlab.repodesk.infrastructure.telemetry;

import com.agentlab.repodesk.domain.feedback.FeedbackRepository;
import com.agentlab.repodesk.domain.feedback.Thumb;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import lombok.RequiredArgsConstructor;

import java.util.Locale;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeedbackMeters implements MeterBinder {

  static final String NAME = "agentlab.feedback";

  private final FeedbackRepository feedback;

  @Override
  public void bindTo(MeterRegistry meters) {
    for (var thumb : Thumb.values()) {
      Gauge.builder(NAME, () -> feedback.count(thumb))
          .description("Thumbs on the agent's answers")
          .tag("thumb", thumb.name().toLowerCase(Locale.ROOT))
          .register(meters);
    }
  }
}
