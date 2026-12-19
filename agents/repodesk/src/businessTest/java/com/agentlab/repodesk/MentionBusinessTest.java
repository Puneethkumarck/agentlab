package com.agentlab.repodesk;

import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.CHANNEL;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.OTHER_MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.PARENT;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.WORKING;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.botMention;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.directMention;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.directMessage;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.editedMention;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.editedMessage;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.groupDirectMention;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.mention;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.mentionInThread;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.message;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.messageWithoutMention;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.oldStyleBotMention;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.threadMessage;
import static com.agentlab.repodesk.test.slack.SlackAction.acknowledged;
import static com.agentlab.repodesk.test.slack.SlackAction.reacted;
import static com.agentlab.repodesk.test.slack.SlackAction.replied;
import static com.agentlab.repodesk.test.slack.SlackAction.unreacted;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.test.slack.StandInSlack;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class MentionBusinessTest extends SlackBusinessTest {

  static Stream<String> ignoredEvents() {
    return Stream.of(
        messageWithoutMention(),
        message(MESSAGE),
        groupDirectMention(),
        directMessage(),
        directMention(),
        editedMessage(),
        editedMention(),
        botMention(),
        oldStyleBotMention());
  }

  @Test
  void shouldAcknowledgeThenShowWorkingThenReplyInThread() {
    // given
    var envelope = slack.send(mention(MESSAGE));

    // when
    slack.awaitAction(unreacted(CHANNEL, MESSAGE, WORKING));

    // then
    assertThat(slack.actions())
        .containsExactly(
            acknowledged(envelope),
            reacted(CHANNEL, MESSAGE, WORKING),
            replied(CHANNEL, MESSAGE, REPLY),
            unreacted(CHANNEL, MESSAGE, WORKING));
  }

  @Test
  void shouldReplyUnderTheParentWhenMentionedInsideAThread() {
    // given
    slack.putThread(PARENT, List.of(threadMessage(PARENT, "U123ABC456", "Is main broken?")));
    var envelope = slack.send(mentionInThread(MESSAGE, PARENT));

    // when
    slack.awaitAction(unreacted(CHANNEL, MESSAGE, WORKING));

    // then
    assertThat(slack.actions())
        .containsExactly(
            acknowledged(envelope),
            reacted(CHANNEL, MESSAGE, WORKING),
            replied(CHANNEL, PARENT, REPLY),
            unreacted(CHANNEL, MESSAGE, WORKING));
  }

  @ParameterizedTest
  @MethodSource("ignoredEvents")
  void shouldOnlyAcknowledgeOtherMessages(String event) {
    // given
    var ignored = slack.send(event);
    slack.awaitAction(acknowledged(ignored));
    var mention = slack.send(mention(OTHER_MESSAGE));

    // when
    slack.awaitAction(unreacted(CHANNEL, OTHER_MESSAGE, WORKING));

    // then
    assertThat(slack.actions())
        .containsExactly(
            acknowledged(ignored),
            acknowledged(mention),
            reacted(CHANNEL, OTHER_MESSAGE, WORKING),
            replied(CHANNEL, OTHER_MESSAGE, REPLY),
            unreacted(CHANNEL, OTHER_MESSAGE, WORKING));
  }

  @Test
  void shouldReplyOnceWhenSlackSendsTheMentionAsAMessageToo() {
    // given
    var asMessage = slack.send(message(MESSAGE));
    slack.awaitAction(acknowledged(asMessage));
    var asMention = slack.send(mention(MESSAGE));

    // when
    slack.awaitAction(unreacted(CHANNEL, MESSAGE, WORKING));

    // then
    assertThat(slack.actions())
        .containsExactly(
            acknowledged(asMessage),
            acknowledged(asMention),
            reacted(CHANNEL, MESSAGE, WORKING),
            replied(CHANNEL, MESSAGE, REPLY),
            unreacted(CHANNEL, MESSAGE, WORKING));
  }

  @Test
  void shouldAnswerTheNextMentionWhileOneReplyIsHeldUp() {
    // given
    slack.holdReplyTo(MESSAGE);
    slack.send(mention(MESSAGE));
    slack.awaitAction(reacted(CHANNEL, MESSAGE, WORKING));
    var second = slack.send(mention(OTHER_MESSAGE));

    // when
    slack.awaitAction(unreacted(CHANNEL, OTHER_MESSAGE, WORKING));

    // then
    assertThat(slack.actions())
        .contains(acknowledged(second), replied(CHANNEL, OTHER_MESSAGE, REPLY))
        .doesNotContain(replied(CHANNEL, MESSAGE, REPLY));
  }

  @Test
  void shouldReplyWhenSlackRefusesTheReaction() {
    // given
    slack.refuseOnce(StandInSlack.ADD_REACTION, "too_many_reactions");
    var envelope = slack.send(mention(MESSAGE));

    // when
    slack.awaitAction(unreacted(CHANNEL, MESSAGE, WORKING));

    // then
    assertThat(slack.actions())
        .containsExactly(
            acknowledged(envelope),
            replied(CHANNEL, MESSAGE, REPLY),
            unreacted(CHANNEL, MESSAGE, WORKING));
  }
}
