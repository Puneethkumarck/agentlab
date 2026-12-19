package com.agentlab.teamqa;

import static com.agentlab.teamqa.test.fixtures.SlackEventFixtures.MESSAGE;
import static com.agentlab.teamqa.test.fixtures.SlackEventFixtures.OTHER_MESSAGE;
import static com.agentlab.teamqa.test.fixtures.SlackEventFixtures.WORKING;
import static com.agentlab.teamqa.test.fixtures.SlackEventFixtures.mention;
import static com.agentlab.teamqa.test.slack.SlackAction.acknowledged;
import static com.agentlab.teamqa.test.slack.SlackAction.unreacted;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.teamqa.test.slack.StandInSlack;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.TestPropertySource;

@ExtendWith(OutputCaptureExtension.class)
@TestPropertySource(
    properties = {
      "logging.level.root=debug",
      "logging.level.com.slack.api=debug",
      "logging.level.okhttp3=debug"
    })
class SlackFailureLoggingBusinessTest extends SlackBusinessTest {

  @Test
  void shouldLogFailuresWithTheirCodesAndNeverATokenAtDebugLevel(CapturedOutput output) {
    // given
    slack.awaitConnectionsOpened(1);
    var before = slack.connectionsOpened();
    slack.refuseOnce(StandInSlack.OPEN_CONNECTION, "internal_error");
    slack.closeSocket();
    slack.awaitConnectionsOpened(before + 1);
    slack.failOnce(StandInSlack.POST_MESSAGE, 500);
    slack.refuseOnce(StandInSlack.ADD_REACTION, "too_many_reactions");
    slack.awaitAction(acknowledged(slack.send(mention(MESSAGE))));
    slack.awaitUsed();
    slack.send(mention(OTHER_MESSAGE));

    // when
    slack.awaitAction(unreacted(OTHER_MESSAGE, WORKING));

    // then
    assertThat(output.getAll())
        .contains("AGL-TMQ-0200", "AGL-TMQ-0201", "AGL-TMQ-0202")
        .doesNotContain(StandInSlack.APP_TOKEN, StandInSlack.BOT_TOKEN);
  }
}
