package com.agentlab.repodesk;

import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.answers;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.readsFile;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.CHANNEL;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.OTHER_MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.WORKING;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.mention;
import static com.agentlab.repodesk.test.slack.SlackAction.unreacted;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.repodesk.test.github.StandInGitHub;
import com.agentlab.repodesk.test.slack.StandInSlack;

import java.util.function.Consumer;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.TestPropertySource;

@ExtendWith(OutputCaptureExtension.class)
@TestPropertySource(
    properties = {
      "logging.level.root=debug",
      "logging.level.com.slack.api=debug",
      "logging.level.okhttp3=debug",
      "logging.level.io.modelcontextprotocol=debug"
    })
class SlackFailureLoggingBusinessTest extends SlackBusinessTest {

  private static final String RUN_ID = "[0-9a-f-]{36}";

  static Stream<Arguments> refusedConnections() {
    return Stream.of(
        arguments(
            named(
                "refused with an error",
                (Runnable) () -> slack.refuseOnce(StandInSlack.OPEN_CONNECTION, "internal_error"))),
        arguments(named("a dead socket", (Runnable) slack::giveDeadSocketOnce)));
  }

  static Stream<Arguments> failedReplies() {
    return Stream.of(
        arguments(
            named(
                "refused",
                (Runnable) () -> slack.refuseOnce(StandInSlack.POST_MESSAGE, "is_archived")),
            "AGL-RPD-0201"),
        arguments(
            named("server error", (Runnable) () -> slack.failOnce(StandInSlack.POST_MESSAGE, 500)),
            "AGL-RPD-0202"));
  }

  @ParameterizedTest
  @MethodSource("refusedConnections")
  void shouldLogFailedConnectionWithItsCodeAndNoToken(Runnable refuse, CapturedOutput output) {
    // given
    slack.awaitConnectionsOpened(1);
    var before = slack.connectionsOpened();
    refuse.run();
    slack.askToReconnect();
    slack.awaitUsed();
    slack.closeSocket();

    // when
    slack.awaitConnectionsOpened(before + 1);

    // then
    assertThat(output.getAll())
        .contains("AGL-RPD-0200")
        .doesNotContain(
            StandInSlack.APP_TOKEN, StandInSlack.BOT_TOKEN, StandInGitHub.TOKEN, "auth.test");
  }

  @ParameterizedTest
  @MethodSource("failedReplies")
  void shouldLogFailedReplyWithItsCodeAndAnswerTheNextMention(
      Runnable fail, String code, CapturedOutput output) {
    // given
    fail.run();
    slack.send(mention(MESSAGE));
    slack.awaitUsed();
    slack.send(mention(OTHER_MESSAGE));

    // when
    slack.awaitAction(unreacted(CHANNEL, OTHER_MESSAGE, WORKING));

    // then
    assertThat(output.getAll())
        .contains(code)
        .doesNotContain(
            StandInSlack.APP_TOKEN, StandInSlack.BOT_TOKEN, StandInGitHub.TOKEN, "auth.test");
  }

  @Test
  void shouldLogTheCodeOfARunWithoutAnAnswerAndNoToken(CapturedOutput output) {
    // given
    gitHub.failCalls(1);
    anthropic.stubConversation(
        readsFile("README.md"), answers("Plain", "Details", 9), answers("Plain", "Details", 9));

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).isEqualTo(NO_ANSWER);
    assertThat(gitHub.calls()).hasSize(1);
    assertThat(output.getAll())
        .contains("AGL-RPD-0001")
        .doesNotContain(StandInSlack.BOT_TOKEN, StandInGitHub.TOKEN);
  }

  static Stream<Arguments> runsWithoutAnAnswer() {
    return Stream.of(
        arguments(
            (Consumer<AnthropicStubs>)
                model ->
                    model.stubConversation(
                        readsFile("README.md"), readsFile("README.md"), readsFile("README.md")),
            "AGL-RPD-0009 Run " + RUN_ID + " ended STAGNATED"),
        arguments(
            (Consumer<AnthropicStubs>) model -> model.stubFailure(500),
            "AGL-RPD-0002 No answer.*No model is available for run " + RUN_ID),
        arguments(
            (Consumer<AnthropicStubs>) model -> model.stubFailure(400),
            "AGL-RPD-0004 No answer.*The model failed for run " + RUN_ID));
  }

  @ParameterizedTest
  @MethodSource("runsWithoutAnAnswer")
  void shouldLogTheRunAndItsCodeWhenThereIsNoAnswer(
      Consumer<AnthropicStubs> script, String logged, CapturedOutput output) {
    // given
    script.accept(anthropic);

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).isEqualTo(NO_ANSWER);
    assertThat(output.getAll()).containsPattern("(?s)" + logged);
  }
}
