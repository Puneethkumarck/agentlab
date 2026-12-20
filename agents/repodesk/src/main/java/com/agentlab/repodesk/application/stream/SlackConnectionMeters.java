package com.agentlab.repodesk.application.stream;

import com.agentlab.repodesk.application.config.SlackProperties;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SlackConnectionMeters implements MeterBinder {

  static final String CONNECTED = "agentlab.slack.connected";

  private final SlackSocket socket;
  private final SlackProperties properties;

  @Override
  public void bindTo(MeterRegistry meters) {
    if (properties.hasTokens()) {
      Gauge.builder(CONNECTED, () -> socket.isConnected() ? 1 : 0)
          .description("1 while the last check found the connection to Slack working")
          .register(meters);
    }
  }
}
