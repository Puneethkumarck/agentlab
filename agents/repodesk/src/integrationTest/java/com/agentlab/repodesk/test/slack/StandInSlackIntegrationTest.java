package com.agentlab.repodesk.test.slack;

import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.CHANNEL;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.WORKING;
import static com.agentlab.repodesk.test.slack.SlackAction.acknowledged;
import static com.agentlab.repodesk.test.slack.SlackAction.reacted;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.Test;

class StandInSlackIntegrationTest {

  private static final String ENVELOPE = "envelope-1";

  @AutoClose private final StandInSlack slack = StandInSlack.start();

  @Test
  void shouldLogAcknowledgementBeforeLaterCallWhenSocketThreadIsHeld() {
    // given
    try (var caller = SlackCaller.connectedTo(slack)) {
      slack.holdSocketUntilNextCall();
      caller.acknowledge(ENVELOPE);
      caller.react(MESSAGE);

      // when
      slack.awaitAction(acknowledged(ENVELOPE));
    }

    // then
    assertThat(slack.actions())
        .containsExactly(acknowledged(ENVELOPE), reacted(CHANNEL, MESSAGE, WORKING));
  }

  @Test
  void shouldLogCallFirstWhenItWasAnsweredBeforeAcknowledgement() {
    // given
    try (var caller = SlackCaller.connectedTo(slack)) {
      caller.react(MESSAGE);
      caller.acknowledge(ENVELOPE);

      // when
      slack.awaitAction(acknowledged(ENVELOPE));
    }

    // then
    assertThat(slack.actions())
        .containsExactly(reacted(CHANNEL, MESSAGE, WORKING), acknowledged(ENVELOPE));
  }

  @Test
  void shouldLogCallWhenConnectionClosesInsteadOfAnswering() {
    // given
    try (var caller = SlackCaller.closingWhenPinged(slack)) {

      // when
      caller.react(MESSAGE);
    }

    // then
    assertThat(slack.actions()).containsExactly(reacted(CHANNEL, MESSAGE, WORKING));
  }
}
