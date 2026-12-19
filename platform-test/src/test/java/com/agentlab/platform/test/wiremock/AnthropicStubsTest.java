package com.agentlab.platform.test.wiremock;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.cutOff;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.emptyReply;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.refusal;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.withCacheUsage;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.withThinking;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.withUsage;
import static com.agentlab.platform.test.wiremock.HttpFixtures.postMessage;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.recording.ModelRecordings;

import tools.jackson.databind.json.JsonMapper;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AnthropicStubsTest {

  private final AnthropicStubs stubs = new AnthropicStubs(SharedWireMock.server());
  private final HttpClient http = HttpClient.newHttpClient();
  private final JsonMapper json = JsonMapper.builder().build();

  @BeforeEach
  void resetWireMock() {
    SharedWireMock.server().resetAll();
  }

  @Test
  void shouldAnswerSuccessiveCallsInScriptOrder() throws Exception {
    // given
    var first = toolUse("toolu_1", "exchange_rate", "{\"from\":\"NOK\",\"to\":\"EUR\"}");
    var second = endTurn("done");
    stubs.stubConversation(first, second);
    var firstReply = postMessage(http, "{\"turn\":1}").body();

    // when
    var secondReply = postMessage(http, "{\"turn\":2}").body();

    // then
    assertThat(json.readTree(firstReply)).isEqualTo(json.readTree(first));
    assertThat(json.readTree(secondReply)).isEqualTo(json.readTree(second));
  }

  @Test
  void shouldReplayARecordingsBodiesInOrderWhateverTheRequestHolds() throws Exception {
    // given
    var recording = ModelRecordings.resource("two-steps");
    stubs.replay(recording);
    var firstReply = postMessage(http, "{\"system\":\"a prompt edited since\"}").body();

    // when
    var secondReply = postMessage(http, "{\"anything\":true}").body();

    // then
    assertThat(List.of(json.readTree(firstReply), json.readTree(secondReply)))
        .isEqualTo(recording.replies());
  }

  @Test
  void shouldReadBackRequestBodiesInOrder() throws Exception {
    // given
    stubs.stubConversation(endTurn("one"), endTurn("two"));
    postMessage(http, "{\"turn\":1}");
    postMessage(http, "{\"turn\":2}");

    // when
    var requests = stubs.messageRequests();

    // then
    assertThat(requests)
        .containsExactly(json.readTree("{\"turn\":1}"), json.readTree("{\"turn\":2}"));
  }

  @Test
  void shouldScriptToolUseAsAnthropicMessage() {
    // when
    var body = json.readTree(toolUse("toolu_1", "exchange_rate", "{\"from\":\"NOK\"}"));

    // then
    assertThat(body.get("stop_reason").asString()).isEqualTo("tool_use");
    assertThat(body.get("content").get(0))
        .isEqualTo(
            json.readTree(
                "{\"type\":\"tool_use\",\"id\":\"toolu_1\",\"name\":\"exchange_rate\",\"input\":{\"from\":\"NOK\"}}"));
  }

  @Test
  void shouldReplaceUsageOfScriptedReply() {
    // given
    var expected =
        json.readTree(
            endTurn("done")
                .replace("\"input_tokens\":100", "\"input_tokens\":900")
                .replace("\"output_tokens\":20", "\"output_tokens\":200"));

    // when
    var body = json.readTree(withUsage(endTurn("done"), 900, 200));

    // then
    assertThat(body).isEqualTo(expected);
  }

  @Test
  void shouldReportCacheTokensOfScriptedReply() {
    // given
    var expected =
        json.readTree(
            endTurn("done")
                .replace("\"cache_creation_input_tokens\":0", "\"cache_creation_input_tokens\":300")
                .replace("\"cache_read_input_tokens\":0", "\"cache_read_input_tokens\":2000"));

    // when
    var body = json.readTree(withCacheUsage(endTurn("done"), 2000, 300));

    // then
    assertThat(body).isEqualTo(expected);
  }

  @Test
  void shouldDelaySlowConversationReplies() throws Exception {
    // given
    stubs.stubSlowConversation(Duration.ofMillis(300), endTurn("late"));
    var start = System.nanoTime();

    // when
    var reply = postMessage(http, "{\"turn\":1}").body();

    // then
    assertThat(Duration.ofNanos(System.nanoTime() - start))
        .isGreaterThanOrEqualTo(Duration.ofMillis(300));
    assertThat(json.readTree(reply)).isEqualTo(json.readTree(endTurn("late")));
  }

  @Test
  void shouldAnswerEachModelFromItsOwnStubs() throws Exception {
    // given
    stubs.stubFailureFor("primary", 500);
    stubs.stubConversationFor("fallback", endTurn("one"), endTurn("two"));
    var primaryFirst = postMessage(http, "{\"model\":\"primary\"}");
    var fallbackFirst = postMessage(http, "{\"model\":\"fallback\"}");
    var primarySecond = postMessage(http, "{\"model\":\"primary\"}");

    // when
    var fallbackSecond = postMessage(http, "{\"model\":\"fallback\"}");

    // then
    assertThat(primaryFirst.statusCode()).isEqualTo(500);
    assertThat(primarySecond.statusCode()).isEqualTo(500);
    assertThat(json.readTree(fallbackFirst.body())).isEqualTo(json.readTree(endTurn("one")));
    assertThat(json.readTree(fallbackSecond.body())).isEqualTo(json.readTree(endTurn("two")));
    assertThat(stubs.messageRequestsFor("primary")).hasSize(2);
    assertThat(stubs.messageRequestsFor("fallback")).hasSize(2);
  }

  @Test
  void shouldFailForModelOnceItsScriptedTurnsAreUsed() throws Exception {
    // given
    stubs.stubConversationFor("primary", endTurn("one"));
    stubs.stubFailureFor("primary", 500);
    var first = postMessage(http, "{\"model\":\"primary\"}");

    // when
    var second = postMessage(http, "{\"model\":\"primary\"}");

    // then
    assertThat(json.readTree(first.body())).isEqualTo(json.readTree(endTurn("one")));
    assertThat(second.statusCode()).isEqualTo(500);
  }

  @Test
  void shouldScriptCutOffReplyWithItsText() {
    // when
    var body = json.readTree(cutOff("{\"title\":\"Ha"));

    // then
    assertThat(body.get("stop_reason").asString()).isEqualTo("max_tokens");
    assertThat(body.get("content").get(0).get("text").asString()).isEqualTo("{\"title\":\"Ha");
  }

  @Test
  void shouldScriptRefusalAsAnthropicMessage() {
    // when
    var body = json.readTree(refusal());

    // then
    assertThat(body.get("stop_reason").asString()).isEqualTo("refusal");
    assertThat(body.get("content").isEmpty()).isTrue();
    assertThat(body.get("stop_details").get("type").asString()).isEqualTo("refusal");
  }

  @Test
  void shouldBuildEmptyEndTurnReply() {
    // when
    var body = json.readTree(emptyReply());

    // then
    assertThat(body.get("stop_reason").asString()).isEqualTo("end_turn");
    assertThat(body.get("content").isEmpty()).isTrue();
    assertThat(body.get("usage").get("output_tokens").asInt()).isZero();
  }

  @Test
  void shouldPutThinkingBlockFirst() {
    // when
    var body =
        json.readTree(withThinking(toolUse("toolu_1", "search", "{}"), "let me think", "sig-1"));

    // then
    assertThat(body.get("content").get(0))
        .isEqualTo(
            json.readTree(
                "{\"type\":\"thinking\",\"thinking\":\"let me think\",\"signature\":\"sig-1\"}"));
    assertThat(body.get("content").get(1).get("type").asString()).isEqualTo("tool_use");
  }
}
