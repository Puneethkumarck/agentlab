package com.agentlab.repodesk;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.withCacheUsage;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.findsNothing;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.searches;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.test.fixtures.ModelRequestFixtures;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {"repodesk.run.max-steps=6", "repodesk.run.token-budget=60000"})
class CachedConversationBusinessTest extends SlackBusinessTest {

  @Test
  void shouldOnlyEverAddToTheConversation() {
    // given
    anthropic.stubConversation(
        searches("one"),
        searches("two"),
        endTurn("No answer."),
        searches("three"),
        findsNothing("the refund"));

    // when
    replyTo("What is this?");

    // then
    var requests = anthropic.messageRequests();
    assertThat(requests).hasSize(5);
    assertThat(requests.getLast().toString()).contains("Step 4 of 6", "Step 5 of 6", "No answer.");
    assertThat(requests.stream().skip(1))
        .zipSatisfy(
            requests.subList(0, 4),
            (next, earlier) ->
                assertThat(ModelRequestFixtures.conversation(next))
                    .startsWith(ModelRequestFixtures.conversation(earlier).toArray(String[]::new)));
    assertThat(requests)
        .allSatisfy(
            request -> assertThat(ModelRequestFixtures.marked(request)).hasSizeBetween(3, 4));
  }

  @Test
  void shouldMarkTheLastQuestionAndTheLastToolResult() {
    // given
    anthropic.stubConversation(searches("one"), searches("two"), findsNothing("the refund"));

    // when
    replyTo("What is this?");

    // then
    assertThat(anthropic.messageRequests())
        .extracting(ModelRequestFixtures::marked)
        .satisfiesExactly(
            first -> assertThat(first).containsExactly("tool", "system", "text"),
            second -> assertThat(second).containsExactly("tool", "system", "text", "tool_result"),
            third -> assertThat(third).containsExactly("tool", "system", "text", "tool_result"));
    var last = anthropic.messageRequests().getLast();
    assertThat(ModelRequestFixtures.markedToolResults(last))
        .containsExactly(ModelRequestFixtures.toolResults(last).getLast());
  }

  @Test
  void shouldCountCachedTokensInTheTokenBudget() {
    // given
    anthropic.stubConversation(
        withCacheUsage(searches("one"), 50_000, 10_000), findsNothing("never sent"));

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).isEqualTo(LIMIT_REACHED);
    assertThat(anthropic.messageRequests()).hasSize(1);
  }
}
