package com.agentlab.repodesk;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.slack.test.StandInSlack;
import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.repodesk.test.config.StandIns;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class StartupIntegrationTest {

  private static final TestDatabase DATABASE = SharedPostgres.newDatabase();

  private final StandInSlack slack = StandInSlack.start();

  @AfterEach
  void stopSlack() {
    slack.close();
  }

  @Test
  void shouldWarnAndStayDisconnectedWithoutTokensAndKey(CapturedOutput output) {
    // when
    SpringApplication.run(
            RepodeskApplication.class,
            StandIns.arguments(DATABASE, "--application.slack.api-url=" + slack.apiUrl()))
        .close();

    // then
    assertThat(output.getAll())
        .contains(
            "Not connected to Slack: SLACK_APP_TOKEN and SLACK_BOT",
            "Only mentions are answered: TYPESAFE_API_KEY is not set");
    assertThat(slack.connectionsOpened()).isZero();
  }

  @Test
  void shouldNotStartWithOneToken(CapturedOutput output) {
    // when/then
    assertThatThrownBy(() ->
            SpringApplication.run(
                RepodeskApplication.class,
                StandIns.arguments(
                    DATABASE, "--application.slack.app-token=" + StandInSlack.APP_TOKEN)))
        .hasRootCauseMessage(
            "SLACK_BOT_TOKEN is missing; set both Slack tokens, or neither to run without Slack");
    assertThat(output.getAll())
        .contains("SLACK_BOT_TOKEN is missing")
        .doesNotContain(StandInSlack.APP_TOKEN);
  }

  @Test
  void shouldBeReadyWhileSlackAndGitHubAreAway() {
    // given
    var context =
        SpringApplication.run(
            RepodeskApplication.class,
            StandIns.arguments(
                DATABASE,
                "--application.slack.api-url=http://127.0.0.1:1/api/",
                "--application.clients.github.url=http://127.0.0.1:1",
                "--application.slack.app-token=" + StandInSlack.APP_TOKEN,
                "--application.slack.bot-token=" + StandInSlack.BOT_TOKEN));

    // when
    var readiness = context.getBean(ApplicationAvailability.class).getReadinessState();

    // then
    context.close();
    assertThat(readiness).isEqualTo(ReadinessState.ACCEPTING_TRAFFIC);
  }
}
