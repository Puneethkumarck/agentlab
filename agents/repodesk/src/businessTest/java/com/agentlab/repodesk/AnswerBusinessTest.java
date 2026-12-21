package com.agentlab.repodesk;

import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.answers;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.answersAs;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.answersWithDiagram;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.answersWithTable;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.findsNothing;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.readsFile;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.searches;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.uses;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.CHANNEL;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.MESSAGE;
import static com.agentlab.repodesk.test.github.StandInGitHub.BLOB;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.repodesk.test.github.GitHubCall;
import com.agentlab.repodesk.test.slack.SlackAction;
import com.agentlab.repodesk.test.slack.StandInSlack;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class AnswerBusinessTest extends SlackBusinessTest {

  private static final List<String> COLUMNS = List.of("Issue", "Waits for");
  private static final List<List<String>> ROWS =
      List.of(List.of("#1", "a decision"), List.of("#2", "a `review`"), List.of("#3", ""));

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
            "The class also checks " + "this and ".repeat(13) + "that too.",
            1),
        answers("At most 40 items.", "The class checks:\n- the number\n- the price", 1));

    // when
    var reply = replyTo(QUESTION);

    // then
    assertThat(reply)
        .startsWith("At most 40 items.\n\nThe class checks:\n- the number\n- the price\n\n");
    assertThat(toolResult(2))
        .contains("AGL-RPD-0108", "A sentence has 32 words", "The class also checks this and this");
  }

  @Test
  void shouldPostAnAnswerWithASlightlyLongSentence() {
    // given
    anthropic.stubConversation(
        readsFile(LIMITS),
        answers(
            "At most 40 items.",
            "The class also checks " + "this and ".repeat(10) + "that too.",
            1));

    // when
    var reply = replyTo(QUESTION);

    // then
    assertThat(reply).startsWith("At most 40 items.\n\nThe class also checks this and");
  }

  @Test
  void shouldPostAnAnswerOfTwoHundredWords() {
    // given
    anthropic.stubConversation(
        readsFile(LIMITS),
        answers("At most 40 items here.", "- one more item here\n".repeat(39), 1));

    // when
    var reply = replyTo(QUESTION);

    // then
    assertThat(reply).startsWith("At most 40 items here.\n\n- one more item here");
  }

  @Test
  void shouldMoveAFourthSentenceToTheDetailsWithoutARepair() {
    // given
    anthropic.stubConversation(
        readsFile(LIMITS),
        answers("At most 40. It is a limit. It is fixed. No one changed it.", "See it.", 1));

    // when
    var reply = replyTo(QUESTION);

    // then
    assertThat(reply)
        .startsWith("At most 40. It is a limit. It is fixed.\n\nNo one changed it.\n\nSee it.");
    assertThat(anthropic.messageRequests()).hasSize(2);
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
  void shouldShowSeveralThingsInATable() {
    // given
    anthropic.stubConversation(readsFile(LIMITS), answersWithTable(COLUMNS, ROWS, 1));

    // when
    var reply = replyTo("What waits on a person?");

    // then
    assertThat(reply)
        .startsWith(
            """
            Three things wait.

            The table shows each one.

            - Issue: #1; Waits for: a decision
            - Issue: #2; Waits for: a review
            - Issue: #3; Waits for: -

            *Sources*
            """);
    assertThat(slack.blocks()).singleElement().asString().contains("\"type\":\"table\"");
  }

  @Test
  void shouldRepairATableThatIsTooSmall() {
    // given
    anthropic.stubConversation(
        readsFile(LIMITS),
        answersWithTable(COLUMNS, ROWS.subList(0, 2), 1),
        answers("Two things wait.", "- #1 waits for a decision.\n- #2 waits for a review.", 1));

    // when
    var reply = replyTo("What waits on a person?");

    // then
    assertThat(reply).startsWith("Two things wait.\n\n- #1 waits");
    assertThat(toolResult(2)).contains("AGL-RPD-0108", "The table has 2 rows; give 3 to 10");
  }

  @Test
  void shouldPostTheAnswerAsTextWhenSlackRefusesTheTable() {
    // given
    anthropic.stubConversation(readsFile(LIMITS), answersWithTable(COLUMNS, ROWS, 1));
    slack.refuseOnce(StandInSlack.POST_MESSAGE, "invalid_blocks");

    // when
    var reply = replyTo("What waits on a person?");

    // then
    assertThat(reply).contains("- Issue: #1; Waits for: a decision");
    assertThat(slack.blocks()).containsExactly("");
  }

  @Test
  void shouldAddAPictureOfAFlowToTheThread() {
    // given
    anthropic.stubConversation(
        readsFile("README.md"), answersWithDiagram("A person decides.", "Refund", "Person"));

    // when
    var reply = replyTo("How do refunds work?");

    // then
    assertThat(reply).startsWith("A person decides.\n\nA person approves each one.");
    slack.awaitAction(
        SlackAction.pictured(
            CHANNEL, MESSAGE, "Refund to Person: waits for; Person to Payment: approves"));
    assertThat(slack.pictures())
        .singleElement()
        .satisfies(png -> assertThat(png).startsWith((byte) 0x89, 'P', 'N', 'G'));
  }

  @Test
  void shouldRepairAnArrowToABoxThatDoesNotExist() {
    // given
    anthropic.stubConversation(
        readsFile("README.md"),
        answersWithDiagram("A person decides.", "Refund", "Nobody"),
        answersWithDiagram("A person decides.", "Refund", "Person"));

    // when
    var reply = replyTo("How do refunds work?");

    // then
    assertThat(reply).startsWith("A person decides.");
    assertThat(toolResult(2)).contains("AGL-RPD-0108", "which does not exist");
  }

  @Test
  void shouldAnswerWithoutAPictureWhenSlackRefusesTheUpload() {
    // given
    anthropic.stubConversation(
        readsFile("README.md"), answersWithDiagram("A person decides.", "Refund", "Person"));
    slack.refuseOnce(StandInSlack.GET_UPLOAD_PLACE, "missing_scope");

    // when
    var reply = replyTo("How do refunds work?");

    // then
    assertThat(reply).startsWith("A person decides.");
    slack.awaitUsed();
    assertThat(slack.pictures()).isEmpty();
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
