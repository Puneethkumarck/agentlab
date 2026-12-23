package com.agentlab.platform.slack;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.agentlab.platform.slack.test.RecordingListener;
import com.agentlab.platform.slack.test.SlackAction;
import com.agentlab.platform.slack.test.SlackSettings;
import com.agentlab.platform.slack.test.StandInSlack;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class SlackSocketIntegrationTest {

  private static final String FIRST = "{\"type\":\"message\",\"text\":\"first\"}";
  private static final String SECOND = "{\"type\":\"message\",\"text\":\"second\"}";

  @AutoClose private final StandInSlack slack = StandInSlack.start();

  private final RecordingListener listener =
      new RecordingListener(stopping -> {
        if (!stopping.events().isEmpty()) {
          stopping.acknowledgeAll();
          slack.awaitAction(SlackAction.acknowledged("envelope-1"));
        }
      });
  private final ApplicationContextRunner library =
      new ApplicationContextRunner()
          .withConfiguration(AutoConfigurations.of(SlackAutoConfiguration.class));
  private final ApplicationContextRunner agent =
      library
          .withPropertyValues(SlackSettings.of(slack))
          .withBean(SlackListener.class, () -> listener);

  @Test
  void shouldHandOverAnEventAndLeaveTheAcknowledgementToTheAgent() {
    // when
    agent.run(started -> {
      slack.send(FIRST);
      await().until(() -> !listener.events().isEmpty());
      slack.awaitAllRead();

      // then
      assertThat(slack.actions()).isEmpty();
    });
  }

  @Test
  void shouldTellTheAgentBeforeTheConnectionCloses() {
    // given
    agent.run(started -> {
      slack.send(FIRST);
      await().until(() -> !listener.events().isEmpty());
    });

    // when
    var told = listener.told();

    // then
    assertThat(told).containsExactly("starting", "connected", "stopping", "stopped");
    assertThat(slack.actions()).containsExactly(SlackAction.acknowledged("envelope-1"));
  }

  @Test
  void shouldReceiveEventsAfterSlackAsksForANewConnection() {
    // when
    agent.run(started -> {
      slack.send(FIRST);
      slack.awaitConnectionsOpened(1);
      slack.askToReconnect();
      slack.awaitConnectionsOpened(2);
      slack.send(SECOND);

      // then
      await().untilAsserted(() -> assertThat(listener.events()).containsExactly(FIRST, SECOND));
      assertThat(slack.connectionsOpenedBesideAnother()).isEqualTo(1);
    });
  }

  @Test
  void shouldStartWhileSlackIsAwayAndConnectLater() {
    // given
    slack.failTimes(StandInSlack.OPEN_CONNECTION, 503, 2);

    // when
    agent.run(started -> {
      // then
      assertThat(started).hasNotFailed();
      slack.send(FIRST);
      await().untilAsserted(() -> assertThat(listener.events()).containsExactly(FIRST));
    });
  }

  @Test
  void shouldLogTheAgentsCodeAndConnectLaterWhenSlackRefuses(CapturedOutput output) {
    // when
    agent.run(started -> {
      slack.send(FIRST);
      slack.awaitConnectionsOpened(1);
      slack.refuseOnce(StandInSlack.OPEN_CONNECTION, "internal_error");
      slack.closeSocket();
      slack.awaitConnectionsOpened(2);
      slack.send(SECOND);

      // then
      await().untilAsserted(() -> assertThat(listener.events()).containsExactly(FIRST, SECOND));
      assertThat(output).contains(RecordingListener.CODE + " Not connected to Slack, trying again");
    });
  }

  @Test
  void shouldStartWithoutTokensAndOpenNoConnection(CapturedOutput output) {
    // given
    var withoutTokens =
        library
            .withPropertyValues(SlackSettings.withoutTokens(slack))
            .withBean(SlackListener.class, () -> listener);

    // when
    withoutTokens.run(started -> {
      // then
      assertThat(started).hasNotFailed();
      assertThat(started.getBean(SlackSocket.class).isRunning()).isFalse();
      assertThat(listener.told()).isEmpty();
      assertThat(output).contains("Not connected to Slack: SLACK_APP_TOKEN and SLACK_BOT_TOKEN");
    });
  }

  @Test
  void shouldStartWhenTheAgentSetsNothing() {
    // given
    var withoutSettings = library.withBean(SlackListener.class, () -> listener);

    // when
    withoutSettings.run(started -> {
      // then
      assertThat(started).hasNotFailed();
      assertThat(listener.told()).isEmpty();
    });
  }

  @Test
  void shouldHandOverACommandAndCarryTheNoteOfTheAgent() {
    // when
    agent.run(started -> {
      var envelope = slack.command("C1", "2026-02-10");
      slack.awaitAction(SlackAction.noted(envelope, "On it"));
      await().until(() -> !listener.commands().isEmpty());

      // then
      assertThat(listener.commands())
          .containsExactly(
              new SlackCommand(
                  "/digest", "2026-02-10", "C1", slack.apiUrl() + StandInSlack.PRIVATE_REPLY));
      assertThat(listener.commands().getFirst().toString()).doesNotContain("private-reply");
    });
  }

  @Test
  void shouldOpenNoConnectionWhenASettingOfTheAgentIsMissing(CapturedOutput output) {
    // given
    var incomplete =
        library
            .withPropertyValues(SlackSettings.of(slack))
            .withBean(SlackListener.class, () -> new RecordingListener("NEWS_CHANNEL"));

    // when
    incomplete.run(started -> {
      // then
      assertThat(started.getBean(SlackSocket.class).isRunning()).isFalse();
      assertThat(output).contains("Not connected to Slack: NEWS_CHANNEL is not set");
    });
  }

  @Test
  void shouldStartWithOneTokenWhenSlackIsOptional(CapturedOutput output) {
    // given
    var optional =
        library
            .withPropertyValues(
                "application.slack.optional=true",
                "application.slack.app-token=" + StandInSlack.APP_TOKEN)
            .withBean(SlackListener.class, () -> listener);

    // when
    optional.run(started -> {
      // then
      assertThat(started).hasNotFailed();
      assertThat(started.getBean(SlackSocket.class).isRunning()).isFalse();
      assertThat(output).contains("Not connected to Slack: SLACK_BOT_TOKEN is not set");
    });
  }

  @Test
  void shouldOpenNoConnectionForAnAgentWithoutAListener() {
    // given
    var withoutListener = library.withPropertyValues(SlackSettings.of(slack));

    // when
    withoutListener.run(started -> {
      // then
      assertThat(started)
          .hasSingleBean(SlackCalls.class)
          .doesNotHaveBean(SlackSocket.class)
          .doesNotHaveBean(SlackConnectionMeters.class);
    });
  }

  @Test
  void shouldMeasureTheConnection() {
    // given
    var meters = new SimpleMeterRegistry();

    // when
    agent.run(started -> {
      started.getBean(SlackConnectionMeters.class).bindTo(meters);

      // then
      await().until(() -> meters.get(SlackConnectionMeters.CONNECTED).gauge().value() == 1);
    });
  }
}
