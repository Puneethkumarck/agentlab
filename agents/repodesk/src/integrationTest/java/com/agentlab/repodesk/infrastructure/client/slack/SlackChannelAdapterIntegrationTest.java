package com.agentlab.repodesk.infrastructure.client.slack;

import static com.agentlab.repodesk.test.slack.StandInSlack.ADD_REACTION;
import static com.agentlab.repodesk.test.slack.StandInSlack.POST_MESSAGE;
import static com.agentlab.repodesk.test.slack.StandInSlack.REMOVE_REACTION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.repodesk.AgentIntegrationTest;
import com.agentlab.repodesk.domain.channel.MessageRef;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.exceptions.SlackServerException;
import com.agentlab.repodesk.test.slack.SlackAction;
import com.agentlab.repodesk.test.slack.StandInSlack;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

class SlackChannelAdapterIntegrationTest extends AgentIntegrationTest {

  private static final MessageRef MESSAGE = new MessageRef("C1", "1.2", "1.1");

  private static final StandInSlack slack = StandInSlack.start();

  @Autowired private SlackChannelAdapter adapter;

  @DynamicPropertySource
  static void standInSlack(DynamicPropertyRegistry registry) {
    registry.add("application.slack.api-url", slack::apiUrl);
    registry.add("application.slack.app-token", () -> StandInSlack.APP_TOKEN);
    registry.add("application.slack.bot-token", () -> StandInSlack.BOT_TOKEN);
  }

  @BeforeEach
  void resetSlack() {
    slack.reset();
  }

  @Test
  void shouldReplyUnderTheParentMessage() {
    // when
    adapter.reply(MESSAGE, "Hello");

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
    assertThatThrownBy(() -> adapter.reply(MESSAGE, "Hello"))
        .isInstanceOf(SlackClientException.class)
        .hasMessage("Slack refused chat.postMessage: is_archived");
  }

  @Test
  void shouldCountTooManyRequestsAsRefused() {
    // given
    slack.failOnce(POST_MESSAGE, 429);

    // when/then
    assertThatThrownBy(() -> adapter.reply(MESSAGE, "Hello"))
        .isInstanceOf(SlackClientException.class)
        .hasMessage("Slack refused chat.postMessage: HTTP 429");
  }

  @Test
  void shouldFailWhenSlackAnswersWithAServerError() {
    // given
    slack.failOnce(POST_MESSAGE, 500);

    // when/then
    assertThatThrownBy(() -> adapter.reply(MESSAGE, "Hello"))
        .isInstanceOf(SlackServerException.class)
        .hasMessage("Slack is unavailable for chat.postMessage");
  }
}
