package com.agentlab.platform.test.wiremock;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.withUsage;
import static org.assertj.core.api.Assertions.assertThat;

import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;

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

    // when
    var firstReply = post("{\"turn\":1}");
    var secondReply = post("{\"turn\":2}");

    // then
    assertThat(json.readTree(firstReply)).isEqualTo(json.readTree(first));
    assertThat(json.readTree(secondReply)).isEqualTo(json.readTree(second));
  }

  @Test
  void shouldReadBackRequestBodiesInOrder() throws Exception {
    // given
    stubs.stubConversation(endTurn("one"), endTurn("two"));
    post("{\"turn\":1}");
    post("{\"turn\":2}");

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
  void shouldDelaySlowConversationReplies() throws Exception {
    // given
    stubs.stubSlowConversation(Duration.ofMillis(300), endTurn("late"));
    var start = System.nanoTime();

    // when
    var reply = post("{\"turn\":1}");

    // then
    assertThat(Duration.ofNanos(System.nanoTime() - start))
        .isGreaterThanOrEqualTo(Duration.ofMillis(300));
    assertThat(json.readTree(reply)).isEqualTo(json.readTree(endTurn("late")));
  }

  private String post(String body) throws Exception {
    var request =
        HttpRequest.newBuilder(URI.create(SharedWireMock.baseUrl() + AnthropicStubs.MESSAGES_PATH))
            .header("content-type", "application/json")
            .POST(BodyPublishers.ofString(body))
            .build();
    return http.send(request, BodyHandlers.ofString()).body();
  }
}
