package com.agentlab.newsdesk.infrastructure.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.domain.message.MessageStarter;
import com.agentlab.newsdesk.domain.message.MessageStatus;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import org.junit.jupiter.api.Test;

class DigestMessageMetersTest {

  private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
  private final DigestMessageMeters telemetry = new DigestMessageMeters(meters);

  @Test
  void shouldCountByStarterAndEnding() {
    // given
    telemetry.ended(MessageStarter.COMMAND, MessageStatus.SENT);

    // when
    telemetry.ended(MessageStarter.JOB, MessageStatus.REFUSED);

    // then
    var refused =
        meters.get(DigestMessageMeters.MESSAGES).tags("started_by", "JOB", "status", "REFUSED");
    assertThat(refused.counter().count()).isOne();
  }
}
