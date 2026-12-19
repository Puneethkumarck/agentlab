package com.agentlab.teamqa;

import static com.agentlab.teamqa.test.fixtures.SlackEventFixtures.MESSAGE;
import static com.agentlab.teamqa.test.fixtures.SlackEventFixtures.OTHER_MESSAGE;
import static com.agentlab.teamqa.test.fixtures.SlackEventFixtures.PARENT;
import static com.agentlab.teamqa.test.fixtures.SlackEventFixtures.WORKING;
import static com.agentlab.teamqa.test.fixtures.SlackEventFixtures.botMention;
import static com.agentlab.teamqa.test.fixtures.SlackEventFixtures.directMention;
import static com.agentlab.teamqa.test.fixtures.SlackEventFixtures.directMessage;
import static com.agentlab.teamqa.test.fixtures.SlackEventFixtures.editedMention;
import static com.agentlab.teamqa.test.fixtures.SlackEventFixtures.editedMessage;
import static com.agentlab.teamqa.test.fixtures.SlackEventFixtures.mention;
import static com.agentlab.teamqa.test.fixtures.SlackEventFixtures.mentionInThread;
import static com.agentlab.teamqa.test.fixtures.SlackEventFixtures.message;
import static com.agentlab.teamqa.test.fixtures.SlackEventFixtures.oldStyleBotMention;
import static com.agentlab.teamqa.test.slack.SlackAction.acknowledged;
import static com.agentlab.teamqa.test.slack.SlackAction.reacted;
import static com.agentlab.teamqa.test.slack.SlackAction.replied;
import static com.agentlab.teamqa.test.slack.SlackAction.unreacted;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.teamqa.test.slack.StandInSlack;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class MentionBusinessTest extends SlackBusinessTest {

  static Stream<String> ignoredEvents() {
    return Stream.of(
        message(MESSAGE),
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
    slack.awaitAction(unreacted(MESSAGE, WORKING));

    // then
    assertThat(slack.actions())
        .containsExactly(
            acknowledged(envelope),
            reacted(MESSAGE, WORKING),
            replied(MESSAGE, REPLY),
            unreacted(MESSAGE, WORKING));
  }

  @Test
  void shouldReplyUnderTheParentWhenMentionedInsideAThread() {
    // given
    var envelope = slack.send(mentionInThread(MESSAGE, PARENT));

    // when
    slack.awaitAction(unreacted(MESSAGE, WORKING));

    // then
    assertThat(slack.actions())
        .containsExactly(
            acknowledged(envelope),
            reacted(MESSAGE, WORKING),
            replied(PARENT, REPLY),
            unreacted(MESSAGE, WORKING));
  }

  @ParameterizedTest
  @MethodSource("ignoredEvents")
  void shouldOnlyAcknowledgeOtherMessages(String event) {
    // given
    var ignored = slack.send(event);
    slack.awaitAction(acknowledged(ignored));
    var mention = slack.send(mention(OTHER_MESSAGE));

    // when
    slack.awaitAction(unreacted(OTHER_MESSAGE, WORKING));

    // then
    assertThat(slack.actions())
        .containsExactly(
            acknowledged(ignored),
            acknowledged(mention),
            reacted(OTHER_MESSAGE, WORKING),
            replied(OTHER_MESSAGE, REPLY),
            unreacted(OTHER_MESSAGE, WORKING));
  }

  @Test
  void shouldReplyOnceWhenSlackSendsTheMentionAsAMessageToo() {
    // given
    var asMessage = slack.send(message(MESSAGE));
    slack.awaitAction(acknowledged(asMessage));
    var asMention = slack.send(mention(MESSAGE));

    // when
    slack.awaitAction(unreacted(MESSAGE, WORKING));

    // then
    assertThat(slack.actions())
        .containsExactly(
            acknowledged(asMessage),
            acknowledged(asMention),
            reacted(MESSAGE, WORKING),
            replied(MESSAGE, REPLY),
            unreacted(MESSAGE, WORKING));
  }

  @Test
  void shouldAnswerTheNextMentionWhileOneReplyIsHeldUp() {
    // given
    slack.holdReplyTo(MESSAGE);
    slack.send(mention(MESSAGE));
    slack.awaitAction(reacted(MESSAGE, WORKING));
    slack.send(mention(OTHER_MESSAGE));

    // when
    slack.awaitAction(unreacted(OTHER_MESSAGE, WORKING));

    // then
    assertThat(slack.actions())
        .contains(replied(OTHER_MESSAGE, REPLY))
        .doesNotContain(replied(MESSAGE, REPLY));
  }

  @Test
  void shouldReplyWhenSlackRefusesTheReaction() {
    // given
    slack.refuseOnce(StandInSlack.ADD_REACTION, "too_many_reactions");
    var envelope = slack.send(mention(MESSAGE));

    // when
    slack.awaitAction(unreacted(MESSAGE, WORKING));

    // then
    assertThat(slack.actions())
        .containsExactly(
            acknowledged(envelope), replied(MESSAGE, REPLY), unreacted(MESSAGE, WORKING));
  }
}
