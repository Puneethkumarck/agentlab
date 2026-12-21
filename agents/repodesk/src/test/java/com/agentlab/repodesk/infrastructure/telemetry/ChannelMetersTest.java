package com.agentlab.repodesk.infrastructure.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.domain.channel.MessageRef;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ChannelMetersTest {

  private static final MessageRef MESSAGE = new MessageRef("C1", "1766142000.000100", null);

  private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
  private final ChannelMeters telemetry = new ChannelMeters(meters);

  @Test
  void shouldRecordTheWaitBySlacksClock() {
    // when
    telemetry.answered(MESSAGE, "1766142012.500100");

    // then
    var wait = meters.get(ChannelMeters.WAIT).timer();
    assertThat(wait.count()).isOne();
    assertThat(wait.totalTime(TimeUnit.MILLISECONDS)).isEqualTo(12_500);
    assertThat(wait.getId().getTags()).isEmpty();
  }

  @ParameterizedTest
  @CsvSource({"true, posted", "false, failed"})
  void shouldCountPicturesByResult(boolean posted, String result) {
    // when
    telemetry.picture(posted);

    // then
    assertThat(meters.get(ChannelMeters.PICTURES).tag("result", result).counter().count()).isOne();
  }
}
