package com.agentlab.repodesk;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.agentlab.repodesk.application.stream.SlackSocket;
import com.agentlab.repodesk.test.slack.StandInSlack;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;

import java.time.Duration;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class OperationsBusinessTest extends SlackBusinessTest {

  private static final Set<String> FIXED_LABELS =
      Set.of(
          "agent",
          "agentlab.agent",
          "agentlab.run.outcome",
          "agentlab.screening.decision",
          "error",
          "guard",
          "kind",
          "model",
          "outcome",
          "phi",
          "result",
          "stage",
          "thumb",
          "tool",
          "verdict");

  @Autowired private MeterRegistry meters;
  @Autowired private SlackSocket socket;

  @Test
  void shouldShowWhatWasSpentToday() {
    // given
    alreadySpent("2.41");

    // when
    var spent = meters.get("agentlab.spending.today").gauge().value();

    // then
    assertThat(spent).isEqualTo(2.41);
    assertThat(meters.get("agentlab.spending.cap").gauge().value()).isEqualTo(5);
  }

  @Test
  void shouldMeasureTheWaitForAnAnswer() {
    // given
    var before = meters.timer("agentlab.answer.wait").count();

    // when
    replyTo("Where is the limit?");

    // then
    var wait = meters.get("agentlab.answer.wait").timer();
    assertThat(wait.count()).isEqualTo(before + 1);
    assertThat(wait.max(TimeUnit.SECONDS)).isPositive();
    assertThat(meters.get("agentlab.deliveries.unfinished").gauge().value()).isZero();
  }

  @Test
  void shouldShowTheConnectionToSlack() {
    // given
    var connected = meters.get("agentlab.slack.connected").gauge();

    // when
    await().until(socket::isConnected);

    // then
    assertThat(connected.value()).isOne();
  }

  @Test
  void shouldShowThatTheConnectionToSlackIsLost() {
    // given
    await().until(socket::isConnected);
    var connected = meters.get("agentlab.slack.connected").gauge();
    slack.refuseOnce(StandInSlack.OPEN_CONNECTION, "internal_error");
    slack.closeSocket();

    // when
    await().pollInterval(Duration.ofMillis(10)).until(() -> connected.value() == 0);

    // then
    await().untilAsserted(() -> assertThat(connected.value()).isOne());
  }

  @Test
  void shouldUseOnlyLabelsWithFixedValues() {
    // given
    replyTo("Where is the zanzibar limit?");

    // when
    var labels =
        meters.getMeters().stream()
            .map(Meter::getId)
            .filter(id -> id.getName().startsWith("agentlab."))
            .flatMap(id -> id.getTags().stream())
            .map(Tag::getKey)
            .collect(Collectors.toSet());

    // then
    assertThat(FIXED_LABELS).containsAll(labels);
  }
}
