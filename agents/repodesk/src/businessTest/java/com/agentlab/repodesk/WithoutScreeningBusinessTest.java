package com.agentlab.repodesk;

import static com.agentlab.platform.slack.test.SlackAction.acknowledged;
import static com.agentlab.platform.slack.test.SlackAction.announced;
import static com.agentlab.platform.slack.test.SlackAction.reacted;
import static com.agentlab.platform.slack.test.SlackAction.replied;
import static com.agentlab.platform.slack.test.SlackAction.unreacted;
import static com.agentlab.platform.slack.test.StandInSlack.AGENT_USER;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.CHANNEL;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.OTHER_MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.WORKING;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.joined;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.mention;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.question;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "application.clients.typesafe.api-key=")
class WithoutScreeningBusinessTest extends SlackBusinessTest {

  @Test
  void shouldAnswerOnlyMentionsWithoutAKey() {
    // given
    var ignored = slack.send(question(MESSAGE, "Where is the order limit?"));
    var mention = slack.send(mention(OTHER_MESSAGE));

    // when
    awaitDone(OTHER_MESSAGE);

    // then
    assertThat(jev.requests()).isEmpty();
    assertThat(slack.actions())
        .containsExactlyInAnyOrder(
            acknowledged(ignored),
            acknowledged(mention),
            reacted(CHANNEL, OTHER_MESSAGE, WORKING),
            replied(CHANNEL, OTHER_MESSAGE, REPLY),
            unreacted(CHANNEL, OTHER_MESSAGE, WORKING));
  }

  @Test
  void shouldAskForMentionsWhenItJoinsAChannel() {
    // given
    var line =
        announced(
            CHANNEL,
            "Hi! I answer questions from the GitHub repository acme/shop. Mention me to ask one.");
    var envelope = slack.send(joined(AGENT_USER));

    // when
    slack.awaitAction(line);

    // then
    assertThat(slack.actions()).containsExactly(acknowledged(envelope), line);
  }
}
