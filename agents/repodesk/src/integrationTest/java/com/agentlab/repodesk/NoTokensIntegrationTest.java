package com.agentlab.repodesk;

import static org.assertj.core.api.Assertions.assertThat;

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
}
