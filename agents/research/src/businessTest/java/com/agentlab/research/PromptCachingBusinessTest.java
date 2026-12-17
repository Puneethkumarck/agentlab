package com.agentlab.research;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.withCacheUsage;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.research.api.model.AskQuestionRequest;
import com.agentlab.research.api.model.ResearchResponse;

import tools.jackson.databind.JsonNode;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

class PromptCachingBusinessTest extends BusinessTest {

  private static final String QUESTION = "What is 100 NOK in EUR today?";
  private static final String FALLBACK = "claude-sonnet-5-5";
  private static final String PRIMARY = "claude-opus-5-5";
  private static final String FINAL_ANSWER =
      "{\"answer\":\"100 NOK is 8.51 EUR.\",\"citations\":[0]}";
  private static final int CACHED_PREFIX_TOKENS = 2300;

  PromptCachingBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldAskForCachedSystemPromptAndToolsOnEveryCallOfRun() {
    // given
    frankfurter.stubLatestRate("NOK", "EUR", "2026-12-16", "0.0851");
    anthropic.stubConversation(
        withCacheUsage(
            toolUse("toolu_1", "exchange_rate", "{\"from\":\"NOK\",\"to\":\"EUR\",\"amount\":100}"),
            0,
            CACHED_PREFIX_TOKENS),
        withCacheUsage(toolUse("toolu_2", "final_answer", FINAL_ANSWER), CACHED_PREFIX_TOKENS, 0));

    // when
    var response = ask();

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.ANSWERED);
    var requests = anthropic.messageRequests();
    assertThat(requests).hasSize(2);
    requests.forEach(PromptCachingBusinessTest::assertCacheBreakpoints);
    assertSameCachedPrefix(requests.get(0), requests.get(1));
    assertMessagesExtend(requests.get(0), requests.get(1));
  }

  @Test
  void shouldKeepEarlierMessagesUnchangedWhenRemindingModelToCallFinalAnswer() {
    // given
    anthropic.stubConversation(
        endTurn("100 NOK is about 8.5 EUR."),
        withCacheUsage(
            toolUse("toolu_1", "final_answer", "{\"notAnswerable\":\"the NOK/EUR rate\"}"),
            CACHED_PREFIX_TOKENS,
            0));

    // when
    var response = ask();

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.NOT_FOUND);
    var requests = anthropic.messageRequests();
    assertThat(requests).hasSize(2);
    requests.forEach(PromptCachingBusinessTest::assertCacheBreakpoints);
    assertSameCachedPrefix(requests.get(0), requests.get(1));
    assertMessagesExtend(requests.get(0), requests.get(1));
  }

  @Test
  void shouldAskForCachedPrefixOnFallbackModel() {
    // given
    frankfurter.stubLatestRate("NOK", "EUR", "2026-12-16", "0.0851");
    anthropic.stubFailureFor(PRIMARY, 500);
    anthropic.stubConversationFor(
        FALLBACK, toolUse("toolu_1", "final_answer", "{\"notAnswerable\":\"the NOK/EUR rate\"}"));

    // when
    var response = ask();

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.NOT_FOUND);
    var fallback = anthropic.messageRequestsFor(FALLBACK);
    assertThat(fallback).hasSize(1);
    assertCacheBreakpoints(fallback.getFirst());
  }

  private static void assertCacheBreakpoints(JsonNode request) {
    var system = request.get("system");
    assertThat(system.isArray()).as("system sent as blocks").isTrue();
    assertThat(ephemeral(system.get(system.size() - 1))).as("system block cached").isTrue();
    var tools = request.get("tools");
    assertThat(ephemeral(tools.get(tools.size() - 1))).as("last tool cached").isTrue();
  }

  private static boolean ephemeral(JsonNode block) {
    return "ephemeral".equals(block.path("cache_control").path("type").asString(""));
  }

  private static void assertSameCachedPrefix(JsonNode first, JsonNode second) {
    assertThat(second.get("system").toString()).isEqualTo(first.get("system").toString());
    assertThat(second.get("tools").toString()).isEqualTo(first.get("tools").toString());
  }

  private static void assertMessagesExtend(JsonNode first, JsonNode second) {
    List<JsonNode> earlier = first.get("messages").valueStream().toList();
    List<JsonNode> later = second.get("messages").valueStream().toList();
    assertThat(later).hasSizeGreaterThan(earlier.size());
    assertThat(later.subList(0, earlier.size())).isEqualTo(earlier);
  }

  private ResearchResponse ask() {
    return client
        .post()
        .uri("/v1/questions")
        .body(new AskQuestionRequest(QUESTION))
        .retrieve()
        .body(ResearchResponse.class);
  }
}
