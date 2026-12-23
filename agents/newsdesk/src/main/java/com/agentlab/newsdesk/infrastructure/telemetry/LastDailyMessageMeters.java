package com.agentlab.newsdesk.infrastructure.telemetry;

import com.agentlab.newsdesk.application.config.NewsChannelProperties;
import com.agentlab.newsdesk.domain.message.MessageRecordRepository;
import com.agentlab.platform.slack.SlackSocket;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import lombok.RequiredArgsConstructor;

import java.time.Instant;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LastDailyMessageMeters implements MeterBinder {

  static final String LAST_DAILY = "agentlab.digest.last.daily";

  private final ObjectProvider<SlackSocket> slack;
  private final ObjectProvider<MessageRecordRepository> records;
  private final NewsChannelProperties properties;

  @Override
  public void bindTo(MeterRegistry meters) {
    slack.stream()
        .filter(SlackSocket::isWanted)
        .forEach(_ ->
            Gauge.builder(LAST_DAILY, this::lastDaily)
                .description("When the last daily message was sent, in Unix time; 0 for never")
                .baseUnit("seconds")
                .register(meters));
  }

  private long lastDaily() {
    return records
        .getObject()
        .lastDailySentAt(properties.daysBack())
        .orElse(Instant.EPOCH)
        .getEpochSecond();
  }
}
