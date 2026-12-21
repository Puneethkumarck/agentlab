package com.agentlab.repodesk.infrastructure.client.slack;

import static com.agentlab.repodesk.test.fixtures.AnswerFixtures.TABLE;
import static com.agentlab.repodesk.test.fixtures.AnswerFixtures.table;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.botMessage;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.deletedMessage;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.pictureMessage;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.threadMessage;
import static com.agentlab.repodesk.test.slack.StandInSlack.ADD_REACTION;
import static com.agentlab.repodesk.test.slack.StandInSlack.AGENT_USER;
import static com.agentlab.repodesk.test.slack.StandInSlack.COMPLETE_UPLOAD;
import static com.agentlab.repodesk.test.slack.StandInSlack.GET_UPLOAD_PLACE;
import static com.agentlab.repodesk.test.slack.StandInSlack.POST_MESSAGE;
import static com.agentlab.repodesk.test.slack.StandInSlack.READ_THREAD;
import static com.agentlab.repodesk.test.slack.StandInSlack.REMOVE_REACTION;
import static com.agentlab.repodesk.test.slack.StandInSlack.UPLOAD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.repodesk.AgentIntegrationTest;
import com.agentlab.repodesk.domain.answer.MentionMark;
import com.agentlab.repodesk.domain.answer.Question;
import com.agentlab.repodesk.domain.answer.Source;
import com.agentlab.repodesk.domain.answer.ThreadMessage;
import com.agentlab.repodesk.domain.answer.Writer;
import com.agentlab.repodesk.domain.channel.MessageRef;
import com.agentlab.repodesk.domain.channel.Reply;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.exceptions.SlackServerException;
import com.agentlab.repodesk.test.config.StandIns;
import com.agentlab.repodesk.test.slack.SlackAction;
import com.agentlab.repodesk.test.slack.StandInSlack;

import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

class SlackChannelAdapterIntegrationTest extends AgentIntegrationTest {

  private static final MessageRef MESSAGE = new MessageRef("C1", "1.2", "1.1");

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final Reply WITH_TABLE =
      new Reply(
          "a < b",
          "Details",
          table(3, "a & b"),
          List.of(new Source("a.md", "https://x.test/a")),
          "Note");
  private static final String TEXT_OF_TABLE =
      """
      a &lt; b

      Details

      - Issue: #1; State: a &amp; b
      - Issue: #2; State: a &amp; b
      - Issue: #3; State: a &amp; b

      *Sources*
      • <https://x.test/a|a.md>

      Note\
      """;

  private static final String ANNA = "U0ANNA001";

  private static final StandInSlack slack = StandInSlack.start();

  @Autowired private SlackChannelAdapter adapter;

  @DynamicPropertySource
  static void standInSlack(DynamicPropertyRegistry registry) {
    StandIns.registerSlack(registry, slack);
  }

  @BeforeEach
  void resetSlack() {
    slack.reset();
  }

  @Test
  void shouldReplyUnderTheParentMessage() {
    // when
    adapter.reply(MESSAGE, Reply.of("Hello"));

    // then
    assertThat(slack.actions()).containsExactly(SlackAction.replied("C1", "1.1", "Hello"));
  }

  @Test
  void shouldPostATableBetweenTheTextAndTheSources() {
    // when
    adapter.reply(MESSAGE, WITH_TABLE);

    // then
    assertThat(slack.actions()).containsExactly(SlackAction.replied("C1", "1.1", TEXT_OF_TABLE));
    assertThat(slack.blocks())
        .extracting(JSON::readTree)
        .containsExactly(
            JSON.readTree(
                """
                [
                  {"type":"section","expand":true,
                   "text":{"type":"mrkdwn","verbatim":true,"text":"a &lt; b\\n\\nDetails"}},
                  {"type":"table",
                   "column_settings":[{"is_wrapped":true},{"is_wrapped":true}],
                   "rows":[
                     [{"type":"raw_text","text":"Issue"},{"type":"raw_text","text":"State"}],
                     [{"type":"raw_text","text":"#1"},{"type":"raw_text","text":"a & b"}],
                     [{"type":"raw_text","text":"#2"},{"type":"raw_text","text":"a & b"}],
                     [{"type":"raw_text","text":"#3"},{"type":"raw_text","text":"a & b"}]]},
                  {"type":"section","expand":true,
                   "text":{"type":"mrkdwn","verbatim":true,
                           "text":"*Sources*\\n• <https://x.test/a|a.md>\\n\\nNote"}}
                ]
                """));
  }

  @Test
  void shouldPostAnAnswerWithoutATableAsTextOnly() {
    // when
    adapter.reply(MESSAGE, Reply.of("Hello"));

    // then
    assertThat(slack.blocks()).containsExactly("");
  }

  @Test
  void shouldPostTheTextWhenSlackRefusesTheTable() {
    // given
    slack.refuseOnce(POST_MESSAGE, "invalid_blocks");

    // when
    adapter.reply(MESSAGE, WITH_TABLE);

    // then
    assertThat(slack.actions()).containsExactly(SlackAction.replied("C1", "1.1", TEXT_OF_TABLE));
    assertThat(slack.blocks()).containsExactly("");
  }

  @Test
  void shouldNameTheReasonWhenSlackRefusesTheTextToo() {
    // given
    slack.refuseTimes(POST_MESSAGE, "is_archived", 2);

    // when/then
    assertThatThrownBy(() -> adapter.reply(MESSAGE, WITH_TABLE))
        .isInstanceOf(SlackClientException.class)
        .hasMessage("Slack refused chat.postMessage: is_archived");
    assertThat(slack.actions()).isEmpty();
  }

  @Test
  void shouldNotPostTheTextWhenItWasNotSlackThatRefused() {
    // given
    slack.failOnce(POST_MESSAGE, 408);

    // when/then
    assertThatThrownBy(() -> adapter.reply(MESSAGE, WITH_TABLE))
        .isInstanceOf(SlackClientException.class)
        .hasMessage("Slack refused chat.postMessage: HTTP 408");
    assertThat(slack.actions()).isEmpty();
  }

  @Test
  void shouldPostATableOnceWhenItCannotSeeWhetherItDid() {
    // given
    slack.loseAnswerOnce(POST_MESSAGE);
    slack.refuseOnce(StandInSlack.READ_THREAD, "missing_scope");

    // when/then
    assertThatThrownBy(() -> adapter.reply(MESSAGE, WITH_TABLE))
        .isInstanceOf(SlackClientException.class);
    assertThat(slack.actions()).containsExactly(SlackAction.replied("C1", "1.1", TEXT_OF_TABLE));
  }

  @Test
  void shouldSplitALongListOfSourcesBetweenItsLines() {
    // given
    var sources =
        IntStream.rangeClosed(1, 40)
            .mapToObj(number -> new Source("a".repeat(80) + number, "https://x.test/" + number))
            .toList();
    var reply = new Reply("Plain", "Details", TABLE, sources, "");

    // when
    adapter.reply(MESSAGE, reply);

    // then
    var texts =
        JSON.readTree(slack.blocks().getFirst()).findValues("text").stream()
            .filter(text -> text.isObject())
            .map(text -> text.get("text").asString())
            .toList();
    assertThat(texts)
        .hasSize(3)
        .allSatisfy(text -> assertThat(text).hasSizeLessThanOrEqualTo(3000))
        .startsWith("Plain\n\nDetails");
    assertThat(String.join("\n", texts.subList(1, 3))).isEqualTo(SlackText.afterAnswer(reply));
  }

  @Test
  void shouldUploadAPictureToTheThread() {
    // when
    adapter.addPicture(MESSAGE, new byte[] {1, 2, 3}, "A to B & C");

    // then
    assertThat(slack.actions()).containsExactly(SlackAction.pictured("C1", "1.1", "A to B & C"));
    assertThat(slack.pictures()).containsExactly(new byte[] {1, 2, 3});
    assertThat(adapter.ownRepliesAfter(MESSAGE)).isEmpty();
  }

  static Stream<Arguments> failedUploads() {
    return Stream.of(
        arguments(
            (Runnable) () -> slack.refuseOnce(GET_UPLOAD_PLACE, "missing_scope"),
            "Slack refused files.getUploadURLExternal: missing_scope"),
        arguments(
            (Runnable) () -> slack.failOnce(UPLOAD, 413), "Slack refused the upload: HTTP 413"),
        arguments(
            (Runnable) () -> slack.refuseOnce(COMPLETE_UPLOAD, "channel_not_found"),
            "Slack refused files.completeUploadExternal: channel_not_found"));
  }

  @ParameterizedTest
  @MethodSource("failedUploads")
  void shouldTryAPictureOnce(Runnable fail, String reason) {
    // given
    fail.run();

    // when/then
    assertThatThrownBy(() -> adapter.addPicture(MESSAGE, new byte[] {1}, "A to B"))
        .isInstanceOf(SlackClientException.class)
        .hasMessage(reason);
    assertThat(slack.actions()).isEmpty();
  }

  @Test
  void shouldTreatReactionThatIsAlreadyThereAsDone() {
    // given
    slack.refuseOnce(ADD_REACTION, "already_reacted");

    // when
    adapter.showWorking(MESSAGE);

    // then
    assertThat(slack.actions()).isEmpty();
  }

  @Test
  void shouldTreatReactionThatIsAlreadyGoneAsDone() {
    // given
    slack.refuseOnce(REMOVE_REACTION, "no_reaction");

    // when
    adapter.clearWorking(MESSAGE);

    // then
    assertThat(slack.actions()).isEmpty();
  }

  @Test
  void shouldNameTheReasonWhenSlackRefusesTheReply() {
    // given
    slack.refuseOnce(POST_MESSAGE, "is_archived");

    // when/then
    assertThatThrownBy(() -> adapter.reply(MESSAGE, Reply.of("Hello")))
        .isInstanceOf(SlackClientException.class)
        .hasMessage("Slack refused chat.postMessage: is_archived");
  }

  static Stream<Runnable> passingFailures() {
    return Stream.of(
        () -> slack.failTimes(POST_MESSAGE, 500, 2),
        () -> slack.refuseOnce(POST_MESSAGE, "internal_error"),
        () -> slack.refuseOnce(POST_MESSAGE, "ratelimited"),
        () -> slack.loseAnswerOnce(POST_MESSAGE));
  }

  @ParameterizedTest
  @MethodSource("passingFailures")
  void shouldPostOneReplyWhenAFailurePasses(Runnable fail) {
    // given
    fail.run();
    var reply =
        new Reply(
            "a < b & c", "See `x`.", null, List.of(new Source("a.md", "https://x.test/a")), "");

    // when
    adapter.reply(MESSAGE, reply);

    // then
    assertThat(slack.actions())
        .containsExactly(
            SlackAction.replied(
                "C1",
                "1.1",
                "a &lt; b &amp; c\n\nSee `x`.\n\n*Sources*\n• <https://x.test/a|a.md>"));
  }

  @Test
  void shouldNotPostAgainWhenItCannotSeeWhetherItDid() {
    // given
    slack.loseAnswerOnce(POST_MESSAGE);
    slack.refuseOnce(StandInSlack.READ_THREAD, "missing_scope");

    // when/then
    assertThatThrownBy(() -> adapter.reply(MESSAGE, Reply.of("Hello")))
        .isInstanceOf(SlackClientException.class)
        .hasMessage("Slack refused conversations.replies: missing_scope");
    assertThat(slack.actions()).containsExactly(SlackAction.replied("C1", "1.1", "Hello"));
  }

  @Test
  void shouldFindTheReplyOfTheLastTry() {
    // given
    slack.failTimes(POST_MESSAGE, 500, 2);
    slack.loseAnswerAfterFailures(POST_MESSAGE);

    // when
    adapter.reply(MESSAGE, Reply.of("Hello"));

    // then
    assertThat(slack.actions()).containsExactly(SlackAction.replied("C1", "1.1", "Hello"));
  }

  @Test
  void shouldNameTheReplyItFoundInPlaceOfALostAnswer() {
    // given
    slack.loseAnswerOnce(POST_MESSAGE);

    // when
    var posted = adapter.reply(MESSAGE, Reply.of("Hello"));

    // then
    assertThat(adapter.ownRepliesAfter(MESSAGE)).containsExactly(posted);
  }

  @Test
  void shouldFindOnlyItsOwnRepliesAfterTheMessage() {
    // given
    slack.putThread(
        "1.1",
        List.of(
            threadMessage("1.1", ANNA, "Is main broken?"),
            threadMessage("1.15", AGENT_USER, "An earlier answer"),
            threadMessage("1.2", ANNA, "And now?"),
            threadMessage("1.3", ANNA, "Thanks"),
            threadMessage("1.4", AGENT_USER, "No.")));

    // when
    var replies = adapter.ownRepliesAfter(MESSAGE);

    // then
    assertThat(replies).containsExactly("1.4");
  }

  @Test
  void shouldNotTakeItsOwnPictureForAReply() {
    // given
    slack.putThread(
        "1.1",
        List.of(
            threadMessage("1.1", ANNA, "Is main broken?"),
            threadMessage("1.3", AGENT_USER, "No."),
            pictureMessage("1.4", AGENT_USER)));

    // when
    var replies = adapter.ownRepliesAfter(MESSAGE);

    // then
    assertThat(replies).containsExactly("1.3");
  }

  @Test
  void shouldLeaveOnlyItsOwnPicturesOutOfTheThread() {
    // given
    slack.putThread(
        "1.1",
        List.of(
            threadMessage("1.1", ANNA, "How do refunds work?"),
            pictureMessage("1.11", AGENT_USER),
            pictureMessage("1.12", ANNA)));

    // when
    var thread = adapter.threadBefore(MESSAGE);

    // then
    assertThat(thread.messages())
        .containsExactly(
            new ThreadMessage(Writer.person(ANNA), "How do refunds work?"),
            new ThreadMessage(Writer.person(ANNA), "(a message without text)"));
  }

  @Test
  void shouldFindNoReplyInAThreadThatIsGone() {
    // given
    slack.refuseOnce(READ_THREAD, "thread_not_found");

    // when
    var replies = adapter.ownRepliesAfter(MESSAGE);

    // then
    assertThat(replies).isEmpty();
  }

  @Test
  void shouldFindAReplyWhoseEmojiSlackTurnedIntoNames() {
    // given
    slack.loseAnswerOnce(POST_MESSAGE);

    // when
    adapter.reply(MESSAGE, Reply.of("The \u23f3 goes away"));

    // then
    assertThat(slack.actions())
        .containsExactly(SlackAction.replied("C1", "1.1", "The \u23f3 goes away"));
  }

  @Test
  void shouldWaitAsLongAsSlackAsks() {
    // given
    slack.limitOnce(POST_MESSAGE, 1);
    var before = System.nanoTime();

    // when
    adapter.reply(MESSAGE, Reply.of("Hello"));

    // then
    assertThat(Duration.ofNanos(System.nanoTime() - before)).isGreaterThan(Duration.ofSeconds(1));
    assertThat(slack.actions()).containsExactly(SlackAction.replied("C1", "1.1", "Hello"));
  }

  @Test
  void shouldGiveUpWhenSlackAsksForALongWait() {
    // given
    slack.limitOnce(POST_MESSAGE, 31);

    // when/then
    assertThatThrownBy(() -> adapter.reply(MESSAGE, Reply.of("Hello")))
        .isInstanceOf(SlackServerException.class)
        .hasMessage("Slack is unavailable for chat.postMessage: HTTP 429");
  }

  @Test
  void shouldFailAfterTheThirdServerError() {
    // given
    slack.failTimes(POST_MESSAGE, 500, 3);

    // when/then
    assertThatThrownBy(() -> adapter.reply(MESSAGE, Reply.of("Hello")))
        .isInstanceOf(SlackServerException.class)
        .hasMessage("Slack is unavailable for chat.postMessage: HTTP 500");
    assertThat(slack.actions()).isEmpty();
  }

  @Test
  void shouldTryToRemoveTheReactionAgain() {
    // given
    slack.failTimes(REMOVE_REACTION, 500, 2);

    // when
    adapter.clearWorking(MESSAGE);

    // then
    assertThat(slack.actions())
        .containsExactly(SlackAction.unreacted("C1", "1.2", "hourglass_flowing_sand"));
  }

  @Test
  void shouldTryToAddTheReactionOnce() {
    // given
    slack.failOnce(ADD_REACTION, 500);

    // when/then
    assertThatThrownBy(() -> adapter.showWorking(MESSAGE))
        .isInstanceOf(SlackServerException.class)
        .hasMessage("Slack is unavailable for reactions.add: HTTP 500");
    assertThat(slack.actions()).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {StandInSlack.READ_THREAD, StandInSlack.WHO_AM_I})
  void shouldReadTheThreadWhenAFailurePasses(String method) {
    // given
    slack.putThread("1.1", List.of(threadMessage("1.10", ANNA, "Hello")));
    slack.failTimes(method, 503, 2);

    // when
    var thread = adapter.threadBefore(MESSAGE);

    // then
    assertThat(thread.messages()).containsExactly(new ThreadMessage(Writer.person(ANNA), "Hello"));
  }

  @Test
  void shouldReadTheThreadBeforeTheMessageWithItsWriters() {
    // given
    slack.putThread(
        "1.1",
        List.of(
            threadMessage("1.10", ANNA, "<@U0LAN0Z89> see <https://x.test/a?b&amp;c|this>"),
            threadMessage("1.11", StandInSlack.AGENT_USER, "It is <https://x.test>"),
            botMessage("1.12", StandInSlack.AGENT_BOT, "a &lt; b"),
            botMessage("1.13", "B0OTHER01", "<#C1|general> <!here> <!subteam^S1|@team>"),
            threadMessage("1.14", ANNA, ""),
            threadMessage("1.20", ANNA, "the question"),
            threadMessage("1.21", ANNA, "later")));

    // when
    var thread = adapter.threadBefore(new MessageRef("C1", "1.20", "1.1"));

    // then
    assertThat(thread.messages())
        .containsExactly(
            new ThreadMessage(Writer.person(ANNA), "@you see this (https://x.test/a?b&c)"),
            new ThreadMessage(Writer.AGENT, "It is https://x.test"),
            new ThreadMessage(Writer.AGENT, "a < b"),
            new ThreadMessage(Writer.APP, "#general @here @team"),
            new ThreadMessage(Writer.person(ANNA), "(a message without text)"));
  }

  @Test
  void shouldReadEveryPageAndEachMessageOnce() {
    // given
    slack.putThread(
        "1.1",
        IntStream.range(1_000, 1_450)
            .mapToObj(number -> threadMessage("1." + number, ANNA, "Message " + number))
            .toList());

    // when
    var thread = adapter.threadBefore(new MessageRef("C1", "1.2", "1.1"));

    // then
    assertThat(slack.threadPagesRead()).isEqualTo(3);
    assertThat(thread.messages())
        .hasSize(450)
        .endsWith(new ThreadMessage(Writer.person(ANNA), "Message 1449"));
  }

  @ParameterizedTest
  @ValueSource(strings = {StandInSlack.READ_THREAD, StandInSlack.WHO_AM_I})
  void shouldNameTheReasonWhenSlackRefusesTheThread(String method) {
    // given
    slack.putThread("1.1", List.of());
    slack.refuseOnce(method, "missing_scope");

    // when/then
    assertThatThrownBy(() -> adapter.threadBefore(MESSAGE))
        .isInstanceOf(SlackClientException.class)
        .hasMessage("Slack refused " + method + ": missing_scope");
  }

  @ParameterizedTest
  @ValueSource(strings = {StandInSlack.READ_THREAD, StandInSlack.WHO_AM_I})
  void shouldFailWhenSlackDropsTheConnection(String method) {
    // given
    slack.putThread("1.1", List.of());
    slack.drop(method);

    // when/then
    assertThatThrownBy(() -> adapter.threadBefore(MESSAGE))
        .isInstanceOf(SlackServerException.class)
        .hasMessage("Slack is unavailable for " + method);
  }

  @Test
  void shouldKnowItsOwnId() {
    // when
    var id = adapter.agentId();

    // then
    assertThat(id).isEqualTo(StandInSlack.AGENT_USER);
  }

  @Test
  void shouldAnnounceOutsideAnyThreadAlsoAfterAPassingFailure() {
    // given
    slack.failOnce(POST_MESSAGE, 500);

    // when
    adapter.announce("C1", Reply.of("Hello"));

    // then
    assertThat(slack.actions()).containsExactly(SlackAction.announced("C1", "Hello"));
  }

  @Test
  void shouldShowAnOffer() {
    // when
    adapter.showOffer(MESSAGE);

    // then
    assertThat(slack.actions()).containsExactly(SlackAction.reacted("C1", "1.2", "eyes"));
  }

  @Test
  void shouldReadOneMessageOfAThread() {
    // given
    slack.putThread(
        "1.1",
        List.of(
            threadMessage("1.1", ANNA, "First"),
            threadMessage("1.2", ANNA, "See <#C0789|shop> &amp; <@U0BEN0002>"),
            threadMessage("1.3", ANNA, "Last")));

    // when
    var question = adapter.question(MESSAGE);

    // then
    assertThat(question).contains(Question.of("See #shop & " + MentionMark.of("U0BEN0002"), ANNA));
  }

  @Test
  void shouldReadAMessageWithoutReplies() {
    // given
    slack.putThread("1.2", List.of(threadMessage("1.2", ANNA, "Alone")));

    // when
    var question = adapter.question(new MessageRef("C1", "1.2", null));

    // then
    assertThat(question).contains(Question.of("Alone", ANNA));
  }

  @Test
  void shouldFindNoMessageInAThreadItWasDeletedFrom() {
    // given
    slack.putThread("1.1", List.of(threadMessage("1.1", ANNA, "First")));

    // when
    var question = adapter.question(MESSAGE);

    // then
    assertThat(question).isEmpty();
  }

  @Test
  void shouldFindNoMessageWhenItsThreadIsGone() {
    // when
    var question = adapter.question(MESSAGE);

    // then
    assertThat(question).isEmpty();
  }

  @Test
  void shouldFindNoMessageWhenSlackKeepsOnlyItsPlace() {
    // given
    slack.putThread("1.2", List.of(deletedMessage("1.2"), threadMessage("1.3", ANNA, "Reply")));

    // when
    var question = adapter.question(new MessageRef("C1", "1.2", null));

    // then
    assertThat(question).isEmpty();
  }
}
