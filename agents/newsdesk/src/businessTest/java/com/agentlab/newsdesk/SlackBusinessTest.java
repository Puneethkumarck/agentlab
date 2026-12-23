package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.config.StartedNewsdesk.CHANNEL;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.grouped;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.selected;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyWith;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.writtenAs;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static org.awaitility.Awaitility.await;

import com.agentlab.newsdesk.test.config.MovableClockConfiguration;
import com.agentlab.platform.slack.test.StandInSlack;
import com.agentlab.platform.test.clock.MovableClock;

import java.time.Duration;

import org.jooq.Record;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@DirtiesContext
@Import(MovableClockConfiguration.class)
abstract class SlackBusinessTest extends BusinessTest {

  protected static final StandInSlack slack = StandInSlack.start();

  @Autowired protected MovableClock clock;

  protected SlackBusinessTest(int port) {
    super(port);
  }

  @DynamicPropertySource
  static void standInSlack(DynamicPropertyRegistry registry) {
    registry.add("application.slack.api-url", slack::apiUrl);
    registry.add("application.slack.app-token", () -> StandInSlack.APP_TOKEN);
    registry.add("application.slack.bot-token", () -> StandInSlack.BOT_TOKEN);
    registry.add("application.slack.call-retry-delay", () -> "10ms");
    registry.add("newsdesk.slack.channel", () -> CHANNEL);
  }

  @BeforeEach
  void resetSlack() {
    slack.reset();
    clock.reset();
  }

  protected void stubDigest(String summary) {
    anthropic.stubConversationFor(
        PRIMARY, endTurn(selected(3)), endTurn(grouped(storyWith(3))), endTurn(writtenAs(summary)));
  }

  protected Record endedMessage() {
    await()
        .atMost(Duration.ofSeconds(15))
        .until(() ->
            database
                .fetchOptional("SELECT 1 FROM newsdesk.digest_message WHERE status <> 'SENDING'")
                .isPresent());
    return database.fetchSingle("SELECT * FROM newsdesk.digest_message");
  }
}
