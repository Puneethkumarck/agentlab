package com.agentlab.repodesk.infrastructure.telemetry;

import com.agentlab.repodesk.domain.channel.ChannelTelemetry;
import com.agentlab.repodesk.domain.channel.MessageRef;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.time.Duration;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChannelMeters implements ChannelTelemetry {

  static final String WAIT = "agentlab.answer.wait";
  static final String PICTURES = "agentlab.pictures";

  private final MeterRegistry meters;

  @Override
  public void answered(MessageRef message, String reply) {
    Timer.builder(WAIT)
        .description("From the message to the posted answer, by Slack's clock")
        .publishPercentileHistogram()
        .maximumExpectedValue(Duration.ofMinutes(5))
        .register(meters)
        .record(between(message.timestamp(), reply));
  }

  @Override
  public void picture(boolean posted) {
    Counter.builder(PICTURES)
        .description("Pictures for an answer")
        .tag("result", posted ? "posted" : "failed")
        .register(meters)
        .increment();
  }

  private static Duration between(String asked, String replied) {
    var seconds = new BigDecimal(replied).subtract(new BigDecimal(asked));
    return Duration.ofMillis(seconds.movePointRight(3).longValue());
  }
}
