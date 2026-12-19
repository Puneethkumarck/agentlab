package com.agentlab.repodesk.infrastructure.client.slack;

import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.botMessage;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.threadMessage;
import static com.agentlab.repodesk.test.slack.StandInSlack.ADD_REACTION;
import static com.agentlab.repodesk.test.slack.StandInSlack.POST_MESSAGE;
import static com.agentlab.repodesk.test.slack.StandInSlack.REMOVE_REACTION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.repodesk.AgentIntegrationTest;
import com.agentlab.repodesk.domain.answer.ThreadMessage;
import com.agentlab.repodesk.domain.answer.Writer;
import com.agentlab.repodesk.domain.channel.MessageRef;
import com.agentlab.repodesk.domain.channel.Reply;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.exceptions.SlackServerException;
import com.agentlab.repodesk.test.config.StandIns;
import com.agentlab.repodesk.test.slack.SlackAction;
import com.agentlab.repodesk.test.slack.StandInSlack;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

class SlackChannelAdapterIntegrationTest extends AgentIntegrationTest {

  private static final MessageRef MESSAGE = new MessageRef("C1", "1.2", "1.1");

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

  @Test
  void shouldCountTooManyRequestsAsRefused() {
    // given
    slack.failOnce(POST_MESSAGE, 429);

    // when/then
    assertThatThrownBy(() -> adapter.reply(MESSAGE, Reply.of("Hello")))
        .isInstanceOf(SlackClientException.class)
        .hasMessage("Slack refused chat.postMessage: HTTP 429");
  }

  @Test
  void shouldFailWhenSlackAnswersWithAServerError() {
    // given
    slack.failOnce(POST_MESSAGE, 500);

    // when/then
    assertThatThrownBy(() -> adapter.reply(MESSAGE, Reply.of("Hello")))
        .isInstanceOf(SlackServerException.class)
        .hasMessage("Slack is unavailable for chat.postMessage");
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
}
