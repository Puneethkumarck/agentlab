package com.agentlab.platform.test.recording;

import static com.agentlab.platform.test.recording.RecordingFixtures.ITEM_1;
import static com.agentlab.platform.test.recording.RecordingFixtures.ITEM_2;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static com.agentlab.platform.test.wiremock.HttpFixtures.postMessage;
import static com.agentlab.platform.test.wiremock.HttpFixtures.postStageMessage;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.test.wiremock.AnthropicStubs;

import com.github.tomakehurst.wiremock.WireMockServer;
import tools.jackson.databind.json.JsonMapper;

import java.net.http.HttpClient;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AnthropicRecordingProxyTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final String FIRST =
      toolUse("toolu_1", "weather", "{\"place\":\"Lisbon\"}").replace("msg_scripted", "msg_01AbC");
  private static final String SECOND = endTurn("It is 14 °C.").replace("msg_scripted", "msg_02XyZ");

  private final WireMockServer api =
      new WireMockServer(options().dynamicPort().bindAddress("127.0.0.1"));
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
    postMessage(http, proxy.baseUrl(), "{\"turn\":1}");
    postMessage(http, proxy.baseUrl(), "{\"turn\":2}");

    // when
    var replies = proxy.replies();

    // then
    assertThat(replies)
        .containsExactly(
            JSON.readTree(FIRST.replace("msg_01AbC", "msg_recorded_1")),
            JSON.readTree(SECOND.replace("msg_02XyZ", "msg_recorded_2")));
  }

  @Test
  void shouldKeepRepliesWhoseRequestCarriesAQueryString() throws Exception {
    // given
    postMessage(http, proxy.baseUrl(), "{\"turn\":1}");
    postMessage(http, proxy.baseUrl(), "?beta=true", "{\"turn\":2}");

    // when
    var replies = proxy.replies();

    // then
    assertThat(replies).hasSize(2);
  }

  @Test
  void shouldForwardTheRequestToTheApi() throws Exception {
    // when
    postMessage(http, proxy.baseUrl(), "{\"turn\":1}");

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
    postMessage(http, proxy.baseUrl(), "{\"turn\":1}");

    // when
    var replies = proxy.replies();

    // then
    assertThat(replies).isEmpty();
  }

  @Test
  void shouldForgetEarlierCallsOnReset() throws Exception {
    // given
    postMessage(http, proxy.baseUrl(), "{\"turn\":1}");

    // when
    proxy.reset();

    // then
    assertThat(proxy.replies()).isEmpty();
  }

  @Test
  void shouldKeepTheStageAndInputOfEachReply() throws Exception {
    // given
    postStageMessage(http, proxy.baseUrl(), ITEM_2, "{}");
    postStageMessage(http, proxy.baseUrl(), ITEM_1, "{}");

    // when
    var requests = proxy.requests();

    // then
    assertThat(requests).containsExactly(ITEM_2, ITEM_1);
  }

  @Test
  void shouldHaveNoStageDataWhenNoRequestNamesAStage() throws Exception {
    // given
    postMessage(http, proxy.baseUrl(), "{\"turn\":1}");

    // when
    var requests = proxy.requests();

    // then
    assertThat(requests).isEmpty();
  }

  @Test
  void shouldRefuseWhenOnlySomeRequestsNameAStage() throws Exception {
    // given
    postStageMessage(http, proxy.baseUrl(), ITEM_1, "{}");
    postMessage(http, proxy.baseUrl(), "{\"turn\":2}");

    // when/then
    assertThatThrownBy(() -> proxy.requests())
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("Only 1 of 2 recorded requests name their stage and input");
  }
}
