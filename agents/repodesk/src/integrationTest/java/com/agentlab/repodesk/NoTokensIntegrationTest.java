package com.agentlab.repodesk;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.agentlab.repodesk.application.stream.SlackSocket;

import io.micrometer.core.instrument.MeterRegistry;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.client.RestClient;

class NoTokensIntegrationTest extends AgentIntegrationTest {

  @Autowired private SlackSocket socket;
  @Autowired private MeterRegistry meters;

  @Test
  void shouldBeReadyWithoutConnectingToSlack() {
    // when
    var readiness =
        RestClient.create("http://localhost:" + port)
            .get()
            .uri("/actuator/health/readiness")
            .retrieve()
            .body(String.class);

    // then
    assertThat(readiness).contains("\"status\":\"UP\"");
    assertThat(socket.isRunning()).isFalse();
  }

  @Test
  void shouldReportNoConnectionThatIsNotWanted() {
    // when
    var connected = meters.find("agentlab.slack.connected").gauge();

    // then
    assertThat(connected).isNull();
  }

  @Test
  void shouldMeasureRequestsButNoHealthChecks() {
    // given
    var client = RestClient.create("http://localhost:" + port);
    client.get().uri("/actuator/health/readiness").retrieve().toBodilessEntity();
    client.get().uri("/actuator/disliked").retrieve().toBodilessEntity();

    // when
    await().until(() -> meters.find("http.server.requests").timer() != null);

    // then
    assertThat(meters.get("http.server.requests").timers())
        .extracting(timer -> timer.getId().getTag("uri"))
        .containsOnly("/actuator/disliked");
  }
}
