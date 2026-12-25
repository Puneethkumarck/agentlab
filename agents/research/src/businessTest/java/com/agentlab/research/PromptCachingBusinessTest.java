package com.agentlab.research;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.withCacheUsage;
import static com.agentlab.research.test.TestUtils.assertCacheBreakpoints;
import static com.agentlab.research.test.TestUtils.assertMessagesExtend;
import static com.agentlab.research.test.TestUtils.assertSameCachedPrefix;
import static com.agentlab.research.test.fixtures.ModelRequestFixtures.marks;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.research.test.TestUtils;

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
  void shouldMarkPromptToolsAndQuestionOnEveryCallAndToolResultOnSecond() {
    // given
    frankfurter.stubLatestRate("NOK", "EUR", "2026-12-16", "0.0851");
    anthropic.stubConversation(
        withCacheUsage(
            toolUse("toolu_1", "exchange_rate", "{\"from\":\"NOK\",\"to\":\"EUR\",\"amount\":100}"),
            0,
            CACHED_PREFIX_TOKENS),
        withCacheUsage(toolUse("toolu_2", "final_answer", FINAL_ANSWER), CACHED_PREFIX_TOKENS, 0));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.ANSWERED);
    var requests = anthropic.messageRequests();
    assertThat(requests).hasSize(2);
    requests.forEach(TestUtils::assertCacheBreakpoints);
    assertSameCachedPrefix(requests.get(0), requests.get(1));
    assertMessagesExtend(requests.get(0), requests.get(1));
    assertThat(marks(requests.get(0))).containsExactly("tool wiki_search", "system", "message 0");
    assertThat(marks(requests.get(1)))
        .containsExactly("tool wiki_search", "system", "message 0", "tool_result toolu_1");
    assertThat(requests)
        .allSatisfy(request ->
            assertThat(request.get("tools").valueStream().map(tool -> tool.get("name").asString()))
                .containsExactly(
                    "exchange_rate", "final_answer", "weather", "wiki_page", "wiki_search"));
  }

  @Test
  void shouldMoveMarkToNewestToolResultWithAtMostFourMarks() {
    // given
    frankfurter.stubLatestRate("NOK", "EUR", "2026-12-16", "0.0851");
    frankfurter.stubLatestRate("SEK", "EUR", "2026-12-16", "0.0912");
    anthropic.stubConversation(
        toolUse("toolu_1", "exchange_rate", "{\"from\":\"NOK\",\"to\":\"EUR\",\"amount\":100}"),
        toolUse("toolu_2", "exchange_rate", "{\"from\":\"SEK\",\"to\":\"EUR\",\"amount\":100}"),
        toolUse("toolu_3", "final_answer", FINAL_ANSWER));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.ANSWERED);
    var requests = anthropic.messageRequests();
    assertThat(requests).hasSize(3);
    assertThat(marks(requests.get(2)))
        .containsExactly("tool wiki_search", "system", "message 0", "tool_result toolu_2");
    assertMessagesExtend(requests.get(0), requests.get(1));
    assertMessagesExtend(requests.get(1), requests.get(2));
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
    var response = ask(QUESTION);

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.NOT_FOUND);
    var requests = anthropic.messageRequests();
    assertThat(requests).hasSize(2);
    requests.forEach(TestUtils::assertCacheBreakpoints);
    assertSameCachedPrefix(requests.get(0), requests.get(1));
    assertMessagesExtend(requests.get(0), requests.get(1));
    assertThat(marks(requests.get(1))).containsExactly("tool wiki_search", "system", "message 2");
  }

  @Test
  void shouldAskForCachedPrefixOnFallbackModel() {
    // given
    frankfurter.stubLatestRate("NOK", "EUR", "2026-12-16", "0.0851");
    anthropic.stubFailureFor(PRIMARY, 500);
    anthropic.stubConversationFor(
        FALLBACK, toolUse("toolu_1", "final_answer", "{\"notAnswerable\":\"the NOK/EUR rate\"}"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.NOT_FOUND);
    var fallback = anthropic.messageRequestsFor(FALLBACK);
    assertThat(fallback).hasSize(1);
    assertCacheBreakpoints(fallback.getFirst());
    assertThat(marks(fallback.getFirst()))
        .containsExactly("tool wiki_search", "system", "message 0");
  }
}
