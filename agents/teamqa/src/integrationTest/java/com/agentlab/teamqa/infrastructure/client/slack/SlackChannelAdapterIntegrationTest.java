package com.agentlab.teamqa.infrastructure.client.slack;

import static com.agentlab.teamqa.test.slack.StandInSlack.ADD_REACTION;
import static com.agentlab.teamqa.test.slack.StandInSlack.POST_MESSAGE;
import static com.agentlab.teamqa.test.slack.StandInSlack.REMOVE_REACTION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.teamqa.domain.channel.MessageRef;
import com.agentlab.teamqa.domain.exceptions.SlackCallException;
import com.agentlab.teamqa.test.slack.SlackAction;
import com.agentlab.teamqa.test.slack.StandInSlack;

import com.slack.api.Slack;
import com.slack.api.SlackConfig;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SlackChannelAdapterIntegrationTest {

  private static final MessageRef MESSAGE = new MessageRef("C1", "1.2", "1.1");

  private final StandInSlack slack = StandInSlack.start();
  private SlackChannelAdapter adapter;

  @BeforeEach
  void connectAdapter() {
    var config = new SlackConfig();
    config.setMethodsEndpointUrlPrefix(slack.apiUrl());
    adapter = new SlackChannelAdapter(Slack.getInstance(config).methods(StandInSlack.BOT_TOKEN));
  }

  @AfterEach
  void stopSlack() {
    slack.close();
  }

  @Test
  void shouldReplyUnderTheParentMessage() {
    // when
    adapter.reply(MESSAGE, "Hello");

    // then
    assertThat(slack.actions()).containsExactly(SlackAction.replied("1.1", "Hello"));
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
    assertThatThrownBy(() -> adapter.reply(MESSAGE, "Hello"))
        .isInstanceOf(SlackCallException.class)
        .hasMessage("Slack refused chat.postMessage: is_archived");
  }

  @Test
  void shouldFailWhenSlackAnswersWithAServerError() {
    // given
    slack.failOnce(POST_MESSAGE, 500);

    // when/then
    assertThatThrownBy(() -> adapter.reply(MESSAGE, "Hello"))
        .isInstanceOf(SlackCallException.class)
        .hasMessage("Slack did not answer chat.postMessage");
  }
}
