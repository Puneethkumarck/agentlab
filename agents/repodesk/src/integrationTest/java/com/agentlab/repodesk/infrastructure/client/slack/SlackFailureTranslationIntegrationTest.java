package com.agentlab.repodesk.infrastructure.client.slack;

import static com.agentlab.platform.slack.test.StandInSlack.ADD_REACTION;
import static com.agentlab.platform.slack.test.StandInSlack.GET_UPLOAD_PLACE;
import static com.agentlab.platform.slack.test.StandInSlack.POST_MESSAGE;
import static com.agentlab.platform.slack.test.StandInSlack.READ_THREAD;
import static com.agentlab.platform.slack.test.StandInSlack.REMOVE_REACTION;
import static com.agentlab.platform.slack.test.StandInSlack.WHO_AM_I;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.agentlab.platform.slack.SlackCalls;
import com.agentlab.platform.slack.test.StandInSlack;
import com.agentlab.repodesk.AgentIntegrationTest;
import com.agentlab.repodesk.domain.channel.MessageRef;
import com.agentlab.repodesk.domain.channel.Reply;
import com.agentlab.repodesk.domain.channel.SlackChannel;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.exceptions.SlackServerException;
import com.agentlab.repodesk.test.config.StandIns;

import com.slack.api.methods.MethodsClient;

import java.util.function.Consumer;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

class SlackFailureTranslationIntegrationTest extends AgentIntegrationTest {

  private static final MessageRef MESSAGE = new MessageRef("C1", "1.2", "1.1");

  private static final StandInSlack slack = StandInSlack.start();

  @Autowired private MethodsClient methods;
  @Autowired private SlackCalls calls;

  @DynamicPropertySource
  static void standInSlack(DynamicPropertyRegistry registry) {
    StandIns.registerSlack(registry, slack);
  }

  @BeforeEach
  void resetSlack() {
    slack.reset();
  }

  static Stream<Arguments> everyCall() {
    return Stream.of(
        argumentSet("agentId", WHO_AM_I, (Consumer<SlackChannel>) SlackChannel::agentId),
        argumentSet(
            "threadBefore",
            READ_THREAD,
            (Consumer<SlackChannel>) port -> port.threadBefore(MESSAGE)),
        argumentSet(
            "ownRepliesAfter",
            READ_THREAD,
            (Consumer<SlackChannel>) port -> port.ownRepliesAfter(MESSAGE)),
        argumentSet(
            "question", READ_THREAD, (Consumer<SlackChannel>) port -> port.question(MESSAGE)),
        argumentSet(
            "showOffer", ADD_REACTION, (Consumer<SlackChannel>) port -> port.showOffer(MESSAGE)),
        argumentSet(
            "showWorking",
            ADD_REACTION,
            (Consumer<SlackChannel>) port -> port.showWorking(MESSAGE)),
        argumentSet(
            "clearWorking",
            REMOVE_REACTION,
            (Consumer<SlackChannel>) port -> port.clearWorking(MESSAGE)),
        argumentSet(
            "reply",
            POST_MESSAGE,
            (Consumer<SlackChannel>) port -> port.reply(MESSAGE, Reply.of("Hello"))),
        argumentSet(
            "addPicture",
            GET_UPLOAD_PLACE,
            (Consumer<SlackChannel>) port -> port.addPicture(MESSAGE, new byte[] {1}, "A")),
        argumentSet(
            "link", WHO_AM_I, (Consumer<SlackChannel>) port -> port.link("C1", "1.1", "1.2")),
        argumentSet(
            "announce",
            POST_MESSAGE,
            (Consumer<SlackChannel>) port -> port.announce("C1", Reply.of("Hello"))));
  }

  @ParameterizedTest
  @MethodSource("everyCall")
  void shouldFailWithTheDomainsExceptionWhenSlackRefuses(
      String method, Consumer<SlackChannel> call) {
    // given
    var adapter = new SlackChannelAdapter(methods, calls);
    slack.refuseOnce(method, "missing_scope");

    // when/then
    assertThatThrownBy(() -> call.accept(adapter))
        .isInstanceOf(SlackClientException.class)
        .hasMessage("Slack refused " + method + ": missing_scope");
  }

  @ParameterizedTest
  @MethodSource("everyCall")
  void shouldFailWithTheDomainsExceptionWhenSlackIsDown(
      String method, Consumer<SlackChannel> call) {
    // given
    var adapter = new SlackChannelAdapter(methods, calls);
    slack.failTimes(method, 500, 3);

    // when/then
    assertThatThrownBy(() -> call.accept(adapter))
        .isInstanceOf(SlackServerException.class)
        .hasMessage("Slack is unavailable for " + method + ": HTTP 500");
  }
}
