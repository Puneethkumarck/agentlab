package com.agentlab.repodesk;

import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.answers;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.answersAs;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.findsNothing;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.readsFile;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.searches;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.uses;
import static com.agentlab.repodesk.test.github.StandInGitHub.BLOB;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.repodesk.test.github.GitHubCall;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class AnswerBusinessTest extends SlackBusinessTest {

  private static final String LIMITS = "src/main/java/com/acme/shop/CheckoutLimits.java";
  private static final String GIFT_CARDS =
      "openspec/changes/archive/2026-03-02-gift-cards/proposal.md";
  private static final String QUESTION = "How many items fit in one order?";

  @Test
  void shouldAnswerFromTheCodeWithPlainPartDetailsAndSource() {
    // given
    anthropic.stubConversation(
        searches("MAX_ITEMS"),
        readsFile(LIMITS),
        answers("At most 40 items.", "`MAX_ITEMS` sets it; `allows` checks items > 0 too.", 1));

    // when
    var reply = replyTo(QUESTION);

    // then
    assertThat(reply)
        .isEqualTo(
            "At most 40 items.\n\n`MAX_ITEMS` sets it; `allows` checks items &gt; 0 too.\n\n"
                + "*Sources*\n• <"
                + BLOB
                + LIMITS
                + "|"
                + LIMITS
                + ">");
    assertThat(gitHub.calls())
        .extracting(GitHubCall::tool)
        .containsExactly("search_code", "get_file_contents");
    assertThat(toolResult(2)).contains("\"source\":1", "MAX_ITEMS = 40");
  }

  @Test
  void shouldSayWhatIsMissingWhenTheSourcesDoNotHoldIt() {
    // given
    anthropic.stubConversation(searches("loyalty"), findsNothing("a loyalty programme"));

    // when
    var reply = replyTo("Is there a loyalty programme?");

    // then
    assertThat(reply).isEqualTo("I could not find this in acme/shop: a loyalty programme");
  }

  @Test
  void shouldPostALongMissingPartWithoutARepair() {
    // given
    var missing = "any of " + "it ".repeat(28).strip();
    anthropic.stubConversation(searches("loyalty"), findsNothing(missing));

    // when
    var reply = replyTo("Is there a loyalty programme?");

    // then
    assertThat(reply).isEqualTo("I could not find this in acme/shop: " + missing);
    assertThat(anthropic.messageRequests()).hasSize(2);
  }

  @Test
  void shouldAskForAQuestionWithoutCallingTheModel() {
    // when
    var reply = replyTo("");

    // then
    assertThat(reply).isEqualTo("Ask me something about the code or the docs of acme/shop.");
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldSayWhenAnAnswerRestsOnlyOnAnOldPlan() {
    // given
    anthropic.stubConversation(
        readsFile(GIFT_CARDS), answers("A card holds 200 euros.", "The proposal says so.", 1));

    // when
    var reply = replyTo("How much fits on a gift card?");

    // then
    assertThat(reply)
        .endsWith("\n\nThis comes only from an old plan. The code may have changed since.");
  }

  @Test
  void shouldRepairAnAnswerThatLinksElsewhereAndCallsTheChannel() {
    // given
    anthropic.stubConversation(
        readsFile(LIMITS),
        answers("At most 40. @channel", "See https://evil.example/x", 1, 2),
        answers("At most 40.", "`MAX_ITEMS` sets it.", 1));

    // when
    var reply = replyTo(QUESTION);

    // then
    assertThat(reply).startsWith("At most 40.\n\n").doesNotContain("evil", "@channel");
    assertThat(toolResult(2))
        .contains(
            "AGL-RPD-0108",
            "Source 2 was not read in this run",
            "https://evil.example/x",
            "The text notifies people");
  }

  @Test
  void shouldRepairALongSentenceIntoAListThatKeepsItsLines() {
    // given
    anthropic.stubConversation(
        readsFile(LIMITS),
        answers(
            "At most 40 items.",
            "The class also checks " + "this and ".repeat(10) + "that too.",
            1),
        answers("At most 40 items.", "The class checks:\n- the number\n- the price", 1));

    // when
    var reply = replyTo(QUESTION);

    // then
    assertThat(reply)
        .startsWith("At most 40 items.\n\nThe class checks:\n- the number\n- the price\n\n");
    assertThat(toolResult(2))
        .contains("AGL-RPD-0108", "A sentence has 26 words", "The class also checks this and this");
  }

  static Stream<Arguments> answersWithoutAKnownKind() {
    return Stream.of(
        arguments(answersAs("product", "At most 40.", "`MAX_ITEMS` sets it.", 1)),
        arguments(
            uses(
                "final_answer",
                Map.of("plain", "At most 40.", "details", "Set there.", "sources", List.of(1)))));
  }

  @ParameterizedTest
  @MethodSource("answersWithoutAKnownKind")
  void shouldRepairAnAnswerWithoutAKnownKind(String first) {
    // given
    anthropic.stubConversation(
        readsFile(LIMITS), first, answersAs("code", "At most 40.", "`MAX_ITEMS` sets it.", 1));

    // when
    var reply = replyTo(QUESTION);

    // then
    assertThat(reply).startsWith("At most 40.\n\n");
    assertThat(toolResult(2)).contains("AGL-RPD-0108", "give status, problem, code or explanation");
  }

  @Test
  void shouldGiveTheFixedReplyWhenTheRepairedAnswerIsInvalidToo() {
    // given
    anthropic.stubConversation(
        answers("At most 40.", "I just know.", 1), answers("At most 40.", "Really.", 1));

    // when
    var reply = replyTo(QUESTION);

    // then
    assertThat(reply).isEqualTo(NO_SOURCES);
    assertThat(anthropic.messageRequests()).hasSize(2);
  }

  @Test
  void shouldGiveTheFixedReplyWhenNoModelAnswers() {
    // given
    anthropic.stubFailure(500);

    // when
    var reply = replyTo(QUESTION);

    // then
    assertThat(reply).isEqualTo(MODEL_DOWN);
  }
}
