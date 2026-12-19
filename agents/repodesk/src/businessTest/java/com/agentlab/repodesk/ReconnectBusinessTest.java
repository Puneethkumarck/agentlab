package com.agentlab.repodesk;

import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.CHANNEL;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.WORKING;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.mention;
import static com.agentlab.repodesk.test.slack.SlackAction.replied;
import static com.agentlab.repodesk.test.slack.SlackAction.unreacted;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.test.slack.StandInSlack;

import org.junit.jupiter.api.Test;

class ReconnectBusinessTest extends SlackBusinessTest {

  @Test
  void shouldAnswerAfterSlackAsksForANewConnection() {
    // given
    slack.awaitConnectionsOpened(1);
    var before = slack.connectionsOpened();
    slack.askToReconnect();
    slack.awaitConnectionsOpened(before + 1);
    slack.send(mention(MESSAGE));

    // when
    slack.awaitAction(unreacted(CHANNEL, MESSAGE, WORKING));

    // then
    assertThat(slack.actions()).contains(replied(CHANNEL, MESSAGE, REPLY));
  }

  @Test
  void shouldAnswerAfterTheSocketCloses() {
    // given
    slack.awaitConnectionsOpened(1);
    var before = slack.connectionsOpened();
    slack.closeSocket();
    slack.awaitConnectionsOpened(before + 1);
    slack.send(mention(MESSAGE));

    // when
    slack.awaitAction(unreacted(CHANNEL, MESSAGE, WORKING));

    // then
    assertThat(slack.actions()).contains(replied(CHANNEL, MESSAGE, REPLY));
  }

  @Test
  void shouldAnswerAfterSlackRefusesTheFirstAttemptToReconnect() {
    // given
    slack.awaitConnectionsOpened(1);
    var before = slack.connectionsOpened();
    slack.refuseOnce(StandInSlack.OPEN_CONNECTION, "internal_error");
    slack.closeSocket();
    slack.awaitConnectionsOpened(before + 1);
    slack.send(mention(MESSAGE));

    // when
    slack.awaitAction(unreacted(CHANNEL, MESSAGE, WORKING));

    // then
    assertThat(slack.actions()).contains(replied(CHANNEL, MESSAGE, REPLY));
  }

  @Test
  void shouldAnswerAfterTheNewSocketCannotBeOpened() {
    // given
    slack.awaitConnectionsOpened(1);
    var before = slack.connectionsOpened();
    slack.giveDeadSocketOnce();
    slack.closeSocket();
    slack.awaitConnectionsOpened(before + 1);
    slack.send(mention(MESSAGE));

    // when
    slack.awaitAction(unreacted(CHANNEL, MESSAGE, WORKING));

    // then
    assertThat(slack.actions()).contains(replied(CHANNEL, MESSAGE, REPLY));
  }

  @Test
  void shouldAnswerAfterSlackRefusesTheConnectionItAskedFor() {
    // given
    slack.awaitConnectionsOpened(1);
    slack.refuseOnce(StandInSlack.OPEN_CONNECTION, "internal_error");
    slack.askToReconnect();
    slack.awaitUsed();
    slack.send(mention(MESSAGE));

    // when
    slack.awaitAction(unreacted(CHANNEL, MESSAGE, WORKING));

    // then
    assertThat(slack.actions()).contains(replied(CHANNEL, MESSAGE, REPLY));
  }
}
