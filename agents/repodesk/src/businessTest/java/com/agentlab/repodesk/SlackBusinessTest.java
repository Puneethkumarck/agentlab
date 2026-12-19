package com.agentlab.repodesk;

import com.agentlab.repodesk.test.slack.StandInSlack;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@DirtiesContext
@SpringBootTest(
    webEnvironment = WebEnvironment.RANDOM_PORT,
    properties = {"application.slack.check-interval=500ms", "application.slack.retry-delay=200ms"})
abstract class SlackBusinessTest {

  protected static final String REPLY = "I got your question, but I cannot look anything up yet.";

  protected static final StandInSlack slack = StandInSlack.start();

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
}
