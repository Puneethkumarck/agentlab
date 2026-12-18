package com.agentlab.platform.test.recording;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.wiremock.AnthropicStubs;

import com.github.tomakehurst.wiremock.WireMockServer;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AnthropicRecordingProxyTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final String FIRST =
      toolUse("toolu_1", "weather", "{\"place\":\"Lisbon\"}").replace("msg_scripted", "msg_01AbC");
  private static final String SECOND = endTurn("It is 14 °C.").replace("msg_scripted", "msg_02XyZ");

  private final WireMockServer api = new WireMockServer(options().dynamicPort());
  private final HttpClient http = HttpClient.newHttpClient();
  private AnthropicRecordingProxy proxy;

  @BeforeEach
  void startStandInApi() {
    api.start();
    new AnthropicStubs(api).stubConversation(FIRST, SECOND);
    proxy = AnthropicRecordingProxy.to(api.baseUrl());
  }

  @AfterEach
  void stop() {
    proxy.close();
    api.stop();
  }

  @Test
  void shouldReturnTheApisBodiesInCallOrderWithMessageIdsReplaced() throws Exception {
    // given
    send("{\"turn\":1}");
    send("{\"turn\":2}");

    // when
    var replies = proxy.replies();

    // then
    assertThat(replies)
        .containsExactly(
            JSON.readTree(FIRST.replace("msg_01AbC", "msg_recorded_1")),
            JSON.readTree(SECOND.replace("msg_02XyZ", "msg_recorded_2")));
  }

  @Test
  void shouldForwardTheRequestToTheApi() throws Exception {
    // when
    send("{\"turn\":1}");

    // then
    assertThat(new AnthropicStubs(api).messageRequests())
        .containsExactly(JSON.readTree("{\"turn\":1}"));
  }

  @Test
  void shouldLeaveOutRepliesThatFailed() throws Exception {
    // given
    api.resetAll();
    api.stubFor(
        post(urlPathEqualTo(AnthropicStubs.MESSAGES_PATH)).willReturn(aResponse().withStatus(529)));
    send("{\"turn\":1}");

    // when
    var replies = proxy.replies();

    // then
    assertThat(replies).isEmpty();
  }

  @Test
  void shouldForgetEarlierCallsOnReset() throws Exception {
    // given
    send("{\"turn\":1}");

    // when
    proxy.reset();

    // then
    assertThat(proxy.replies()).isEmpty();
  }

  private void send(String body) throws Exception {
    http.send(
        HttpRequest.newBuilder(URI.create(proxy.baseUrl() + AnthropicStubs.MESSAGES_PATH))
            .header("content-type", "application/json")
            .header("x-api-key", "test-key-not-real")
            .POST(BodyPublishers.ofString(body))
            .build(),
        BodyHandlers.ofString());
  }
}
