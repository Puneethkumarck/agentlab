package com.agentlab.repodesk.test.recording;

import static com.agentlab.repodesk.test.fixtures.RecordingTestFixtures.decision;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.test.typesafe.JevStubs;

import com.github.tomakehurst.wiremock.WireMockServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class JevRecordingProxyTest {

  private final WireMockServer typeSafe =
      new WireMockServer(options().dynamicPort().bindAddress("127.0.0.1"));

  @BeforeEach
  void startTypeSafe() {
    typeSafe.start();
  }

  @AfterEach
  void stopTypeSafe() {
    typeSafe.stop();
  }

  @Test
  void shouldKeepADecisionWithoutItsIds() {
    // given
    var body =
        decision("ignore")
            .toString()
            .replaceFirst("\\{", "{\"id\":\"dec_1\",\"request_id\":\"r-1\",");
    typeSafe.stubFor(post(JevStubs.PATH).willReturn(okJson(body)));
    try (var proxy = JevRecordingProxy.to(typeSafe.baseUrl())) {
      RestClient.create(proxy.baseUrl()).post().uri(JevStubs.PATH).retrieve().toBodilessEntity();

      // when
      var decisions = proxy.decisions();

      // then
      assertThat(decisions).containsExactly(decision("ignore"));
    }
  }
}
