package com.agentlab.repodesk;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.MESSAGES_PATH;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.findsNothing;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.CHANNEL;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.PARENT;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.WORKING;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.mention;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.mentionInThread;
import static com.agentlab.repodesk.test.slack.SlackAction.unreacted;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;

import com.agentlab.platform.guard.Fence;
import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.repodesk.test.config.StandIns;
import com.agentlab.repodesk.test.github.StandInGitHub;
import com.agentlab.repodesk.test.slack.SlackAction;
import com.agentlab.repodesk.test.slack.StandInSlack;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@DirtiesContext
@Import(SlackBusinessTest.MorningOfTheFifth.class)
@SpringBootTest(
    webEnvironment = WebEnvironment.RANDOM_PORT,
    properties = {"application.slack.check-interval=500ms", "application.slack.retry-delay=200ms"})
abstract class SlackBusinessTest {

  protected static final String REPLY = "I could not find this in acme/shop: the answer";
  protected static final String NO_ANSWER =
      "I could not finish looking this up. Please ask again, or ask a smaller question.";

  protected static final StandInSlack slack = StandInSlack.start();
  protected static final StandInGitHub gitHub = StandInGitHub.start();

  protected final AnthropicStubs anthropic = new AnthropicStubs(SharedWireMock.server());

  @TestConfiguration
  static class MorningOfTheFifth {
    @Bean
    @Primary
    Clock morningOfTheFifth() {
      return Clock.fixed(Instant.parse("2026-03-05T08:00:00Z"), ZoneOffset.UTC);
    }
  }

  @Autowired private CircuitBreaker modelCircuitBreaker;

  @DynamicPropertySource
  static void standIns(DynamicPropertyRegistry registry) {
    StandIns.registerSlack(registry, slack);
    StandIns.registerGitHub(registry, gitHub);
    StandIns.registerModel(registry);
  }

  @BeforeEach
  void resetStandIns() {
    slack.reset();
    gitHub.reset();
    modelCircuitBreaker.reset();
    SharedWireMock.server().resetAll();
    SharedWireMock.server()
        .stubFor(post(MESSAGES_PATH).willReturn(okJson(findsNothing("the answer"))));
  }

  protected String replyTo(String question) {
    return replyTo(MESSAGE, MESSAGE, mention(MESSAGE, question));
  }

  protected String replyInThread(String message, String user, String question) {
    return replyTo(message, PARENT, mentionInThread(message, PARENT, user, question));
  }

  protected String userMessage(int request) {
    return anthropic
        .messageRequests()
        .get(request)
        .get("messages")
        .get(0)
        .get("content")
        .asString();
  }

  private String replyTo(String message, String thread, String event) {
    var before = slack.actions().size();
    slack.send(event);
    slack.awaitAction(unreacted(CHANNEL, message, WORKING));
    return slack.actions().stream()
        .skip(before)
        .filter(action -> action.kind() == SlackAction.Kind.REPLIED)
        .filter(action -> action.target().equals(thread))
        .map(SlackAction::value)
        .reduce((one, two) -> one + "\n--- another reply ---\n" + two)
        .orElse("");
  }

  protected String toolResult(int request) {
    var messages = anthropic.messageRequests().get(request).get("messages");
    var result = messages.get(messages.size() - 1).get("content").get(0);
    return Fence.unwrap(result.get("content").asString());
  }
}
