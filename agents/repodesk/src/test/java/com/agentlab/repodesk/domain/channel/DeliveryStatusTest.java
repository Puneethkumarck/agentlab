package com.agentlab.repodesk.domain.channel;

import static com.agentlab.repodesk.domain.channel.DeliveryStatus.ANSWERED;
import static com.agentlab.repodesk.domain.channel.DeliveryStatus.FAILED;
import static com.agentlab.repodesk.domain.channel.DeliveryStatus.IGNORED;
import static com.agentlab.repodesk.domain.channel.DeliveryStatus.OFFERED;
import static com.agentlab.repodesk.domain.channel.DeliveryStatus.RECEIVED;
import static com.agentlab.repodesk.domain.channel.DeliveryStatus.WORKING;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class DeliveryStatusTest {

  @ParameterizedTest
  @EnumSource(names = {"IGNORED", "ANSWERED", "FAILED"})
  void shouldNeverLeaveAFinishedStatus(DeliveryStatus finished) {
    // when
    var next = Arrays.stream(DeliveryStatus.values()).filter(finished::canBecome);

    // then
    assertThat(next).isEmpty();
  }

  @Test
  void shouldKeepAnOfferOpenWhenTheWorkAroundItFails() {
    // when
    var previous = FAILED.previous();

    // then
    assertThat(previous).containsExactlyInAnyOrder(RECEIVED, WORKING);
  }

  @Test
  void shouldIgnoreAnOfferThatWasWithdrawn() {
    // when
    var previous = IGNORED.previous();

    // then
    assertThat(previous).containsExactlyInAnyOrder(RECEIVED, OFFERED, WORKING);
  }

  @Test
  void shouldAnswerOnlyWhatWasReceivedOrInProgress() {
    // when
    var previous = ANSWERED.previous();

    // then
    assertThat(previous).containsExactlyInAnyOrder(RECEIVED, WORKING);
  }
}
