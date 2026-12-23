package com.agentlab.newsdesk.infrastructure.telemetry;

import com.agentlab.newsdesk.domain.message.MessageStarter;
import com.agentlab.newsdesk.domain.message.MessageStatus;
import com.agentlab.newsdesk.domain.message.MessageTelemetry;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DigestMessageMeters implements MessageTelemetry {

  static final String MESSAGES = "agentlab.digest.messages";

  private final MeterRegistry meters;

  @Override
  public void ended(MessageStarter startedBy, MessageStatus status) {
    Counter.builder(MESSAGES)
        .description("Digest messages by who started them and how they ended")
        .tag("started_by", startedBy.name())
        .tag("status", status.name())
        .register(meters)
        .increment();
  }
}
