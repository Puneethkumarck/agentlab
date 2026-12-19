package com.agentlab.repodesk;

import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.CHANNEL;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.OTHER_MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.WORKING;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.mention;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.question;
import static com.agentlab.repodesk.test.slack.SlackAction.acknowledged;
import static com.agentlab.repodesk.test.slack.SlackAction.reacted;
import static com.agentlab.repodesk.test.slack.SlackAction.replied;
import static com.agentlab.repodesk.test.slack.SlackAction.unreacted;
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
}
