package com.agentlab.platform.test.wiremock;

import static com.agentlab.platform.test.recording.RecordingFixtures.ITEM_1;
import static com.agentlab.platform.test.recording.RecordingFixtures.ITEM_2;
import static com.agentlab.platform.test.recording.RecordingFixtures.votes;
import static com.agentlab.platform.test.wiremock.HttpFixtures.postAtOnce;
import static com.agentlab.platform.test.wiremock.HttpFixtures.postMessage;
import static com.agentlab.platform.test.wiremock.HttpFixtures.postStageMessage;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.test.recording.StageRequest;

import com.github.tomakehurst.wiremock.WireMockServer;

import java.net.http.HttpClient;
import java.util.Collections;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

class StageRepliesTest {

  private static final StageRequest WRITE_1 = new StageRequest("write", "items=1");
  private static final int VOTES = 40;

  private final AnthropicStubs stubs = new AnthropicStubs(SharedWireMock.server());
  private final HttpClient http = HttpClient.newHttpClient();
  private final WireMockServer plain =
      new WireMockServer(options().dynamicPort().bindAddress("127.0.0.1"));

  @BeforeEach
  void resetWireMock() {
    SharedWireMock.server().resetAll();
  }

  @AfterEach
  void stopPlainServer() {
    plain.stop();
  }

  @Test
  void shouldAnswerByStageAndInputInAnyOrderWhateverThePromptSays() throws Exception {
    // given
    var recording = votes(ITEM_1, ITEM_2, WRITE_1);
    stubs.replay(recording);
    var write = postStageMessage(http, SharedWireMock.baseUrl(), WRITE_1, "{\"system\":\"new\"}");
    var second = postStageMessage(http, SharedWireMock.baseUrl(), ITEM_2, "{\"system\":\"new\"}");

    // when
    var first = postStageMessage(http, SharedWireMock.baseUrl(), ITEM_1, "{\"system\":\"new\"}");

    // then
    assertThat(recording.bodies()).containsExactly(first.body(), second.body(), write.body());
  }

  @RepeatedTest(20)
  void shouldServeEachReplyOnceToIdenticalRequestsAtOnce() {
    // given
    var recording = votes(Collections.nCopies(VOTES, ITEM_1).toArray(StageRequest[]::new));
    stubs.replay(recording);

    // when
    var replies = postAtOnce(http, VOTES, ITEM_1);

    // then
    assertThat(replies).containsExactlyInAnyOrderElementsOf(recording.bodies());
  }

  @Test
  void shouldStartAgainWithEveryReplay() throws Exception {
    // given
    var recording = votes(ITEM_1);
    stubs.replay(recording);
    postStageMessage(http, SharedWireMock.baseUrl(), ITEM_1, "{}");
    stubs.replay(recording);

    // when
    var reply = postStageMessage(http, SharedWireMock.baseUrl(), ITEM_1, "{}");

    // then
    assertThat(reply.body()).isEqualTo(recording.bodies().getFirst());
  }

  @Test
  void shouldNameEveryRequestWithoutARecordedReply() throws Exception {
    // given
    stubs.replay(votes(ITEM_1));
    postStageMessage(http, SharedWireMock.baseUrl(), ITEM_1, "{}");
    postStageMessage(http, SharedWireMock.baseUrl(), ITEM_2, "{}");
    postStageMessage(http, SharedWireMock.baseUrl(), ITEM_1, "{}");
    postMessage(http, "{}");

    // when/then
    assertThatThrownBy(stubs::failOnUnrecordedRequests)
        .isInstanceOf(AssertionError.class)
        .hasMessage(
            String.join(
                System.lineSeparator(),
                "No recorded reply for stage relevance, input items=2, occurrence 1",
                "No recorded reply for stage relevance, input items=1, occurrence 2",
                "No recorded reply for stage null, input null, occurrence 1"));
  }

  @Test
  void shouldNotFailWhenEveryRequestWasRecorded() throws Exception {
    // given
    stubs.replay(votes(ITEM_1));
    postStageMessage(http, SharedWireMock.baseUrl(), ITEM_1, "{}");

    // when/then
    assertThatCode(stubs::failOnUnrecordedRequests).doesNotThrowAnyException();
  }

  @Test
  void shouldSayWhenTheServerLacksTheExtension() throws Exception {
    // given
    plain.start();
    new AnthropicStubs(plain).replay(votes(ITEM_1));

    // when
    var reply = postStageMessage(http, plain.baseUrl(), ITEM_1, "{}");

    // then
    assertThat(reply.body()).contains("started without the extension stage-replies");
  }
}
