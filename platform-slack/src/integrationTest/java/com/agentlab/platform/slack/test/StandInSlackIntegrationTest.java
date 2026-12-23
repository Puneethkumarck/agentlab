package com.agentlab.platform.slack.test;

import static com.agentlab.platform.slack.test.SlackAction.acknowledged;
import static com.agentlab.platform.slack.test.SlackAction.reacted;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.Test;

class StandInSlackIntegrationTest {

  private static final String CHANNEL = "C123ABC456";
  private static final String MESSAGE = "1766142000.000001";
  private static final String WORKING = "hourglass_flowing_sand";
  private static final String ENVELOPE = "envelope-1";

  @AutoClose private final StandInSlack slack = StandInSlack.start();

  @Test
  void shouldLogAcknowledgementBeforeLaterCallWhenSocketThreadIsHeld() {
    // given
    try (var caller = SlackCaller.connectedTo(slack)) {
      slack.holdSocketUntilNextCall();
      caller.acknowledge(ENVELOPE);
      caller.react(CHANNEL, MESSAGE, WORKING);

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
      caller.react(CHANNEL, MESSAGE, WORKING);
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
      caller.react(CHANNEL, MESSAGE, WORKING);
    }

    // then
    assertThat(slack.actions()).containsExactly(reacted(CHANNEL, MESSAGE, WORKING));
  }
}
