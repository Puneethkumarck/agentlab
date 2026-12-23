package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.config.StartedNewsdesk.CHANNEL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.agentlab.newsdesk.application.config.NewsChannelProperties;
import com.agentlab.newsdesk.test.config.StartedNewsdesk;
import com.agentlab.platform.slack.test.StandInSlack;
import com.agentlab.platform.test.postgres.SharedPostgres;

import org.jooq.DSLContext;
import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(OutputCaptureExtension.class)
class SlackSettingsBusinessTest {

  private static final String APP_TOKEN = "--application.slack.app-token=";
  private static final String BOT_TOKEN = "--application.slack.bot-token=" + StandInSlack.BOT_TOKEN;
  private static final String NEWS_CHANNEL = "--newsdesk.slack.channel=" + CHANNEL;

  @AutoClose private final StandInSlack slack = StandInSlack.start();

  @Test
  void shouldNameTheMissingSettingAndStayOff(CapturedOutput output) {
    // when
    try (var newsdesk =
        StartedNewsdesk.start(
            SharedPostgres.newDatabase(),
            slack,
            APP_TOKEN + StandInSlack.APP_TOKEN,
            NEWS_CHANNEL)) {
      // then
      assertThat(output)
          .contains("Not connected to Slack: NEWSDESK_SLACK_BOT_TOKEN is not set")
          .doesNotContain(StandInSlack.APP_TOKEN);
      assertThat(slack.connectionsOpened()).isZero();
      assertThat(newsdesk.answerToARequestWithoutADate()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
  }

  @Test
  void shouldAnswerRequestsWithAWrongToken(CapturedOutput output) {
    // when
    try (var newsdesk =
        StartedNewsdesk.start(
            SharedPostgres.newDatabase(),
            slack,
            APP_TOKEN + "xapp-1-wrong",
            BOT_TOKEN,
            NEWS_CHANNEL)) {
      await().until(() -> output.getAll().contains("AGL-NWS-0205 Not connected to Slack"));

      // then
      assertThat(newsdesk.answerToARequestWithoutADate()).isEqualTo(HttpStatus.BAD_REQUEST);
      assertThat(output).doesNotContain("xapp-1-wrong", StandInSlack.BOT_TOKEN);
    }
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void shouldNotSendAgainWhatACrashLeftUnfinished(boolean withSlack) {
    // given
    var database = SharedPostgres.newDatabase();
    try (var crashed = StartedNewsdesk.start(database, slack)) {
      crashed
          .context()
          .getBean(DSLContext.class)
          .execute(
              """
              INSERT INTO newsdesk.digest_message
              VALUES (gen_random_uuid(), '2026-02-10', 'C0NEWS001', 'COMMAND', 'SENDING', 1,
                      gen_random_uuid(), NULL, now(), now())
              """);
    }

    // when
    try (var restarted =
        StartedNewsdesk.start(
            database,
            slack,
            APP_TOKEN + StandInSlack.APP_TOKEN,
            BOT_TOKEN,
            withSlack ? NEWS_CHANNEL : NewsChannelProperties.WITHOUT_SLACK)) {
      await().until(() -> slack.connectionsOpened() == (withSlack ? 1 : 0));

      // then
      assertThat(
              restarted
                  .context()
                  .getBean(DSLContext.class)
                  .fetchSingle("SELECT status FROM newsdesk.digest_message")
                  .get("status", String.class))
          .isEqualTo("UNKNOWN");
      assertThat(slack.actions()).isEmpty();
    }
  }

  @Test
  void shouldNameAMissingChannelAndOpenNoConnection(CapturedOutput output) {
    // when
    try (var newsdesk =
        StartedNewsdesk.start(
            SharedPostgres.newDatabase(), slack, APP_TOKEN + StandInSlack.APP_TOKEN, BOT_TOKEN)) {
      // then
      assertThat(output).contains("Not connected to Slack: NEWSDESK_SLACK_CHANNEL is not set");
      assertThat(slack.connectionsOpened()).isZero();
      assertThat(newsdesk.answerToARequestWithoutADate()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
  }
}
