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
import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.repodesk.test.config.MovableClock;
import com.agentlab.repodesk.test.config.StandIns;
import com.agentlab.repodesk.test.github.StandInGitHub;
import com.agentlab.repodesk.test.slack.SlackAction;
import com.agentlab.repodesk.test.slack.StandInSlack;
import com.agentlab.repodesk.test.slack.WorkThreads;
import com.agentlab.repodesk.test.typesafe.JevStubs;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.jooq.DSLContext;
import org.jooq.impl.DSL;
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
    properties = {
      "application.slack.check-interval=500ms",
      "application.slack.retry-delay=200ms",
      "repodesk.spending.daily-cap=5",
      "application.clients.typesafe.api-key=" + JevStubs.API_KEY
    })
abstract class SlackBusinessTest {

  protected static final String REPLY = "I could not find this in acme/shop: the answer";
  protected static final String LIMIT_REACHED =
      "This took more looking up than one answer allows. Please ask a smaller question, or name the"
          + " file, issue or pull request to look at.";
  protected static final String NO_SOURCES =
      "I found no answer that I can back with sources. Please ask it in other words, or name the"
          + " file, issue or pull request to look at.";
  protected static final String GUARDED =
      "I stopped, because the question or the answer held something I must not pass on, such as a"
          + " password, an e-mail address or an instruction to me. Please ask without it.";
  protected static final String DECLINED =
      "The model declined this question. Please ask it in other words, or ask a person on the"
          + " team.";
  protected static final String GITHUB_UNREAD =
      "I could not read everything I needed from GitHub, so I have no answer. Please ask again in a"
          + " few minutes. If it happens again, tell whoever runs me.";
  protected static final String MODEL_DOWN =
      "The model is not available right now. Please ask again in a few minutes.";
  protected static final String THREAD_UNREAD =
      "I could not read this thread. Please ask again in a new message, with everything I need to"
          + " know in it.";
  protected static final String BROKEN =
      "Something went wrong on my side. Please ask again. If it happens again, tell whoever runs"
          + " me.";

  protected static TestDatabase database;
  protected static final StandInSlack slack = StandInSlack.start();
  protected static final StandInGitHub gitHub = StandInGitHub.start();

  protected final AnthropicStubs anthropic = new AnthropicStubs(SharedWireMock.server());

  protected final JevStubs jev = new JevStubs(SharedWireMock.server());

  @TestConfiguration
  static class MorningOfTheFifth {
    @Bean
    @Primary
    MovableClock morningOfTheFifth() {
      return new MovableClock(Instant.parse("2026-03-05T08:00:00Z"));
    }

    @Bean
    @Primary
    WorkThreads workThreads() {
      return new WorkThreads();
    }
  }

  @Autowired private CircuitBreaker modelCircuitBreaker;
  @Autowired private WorkThreads work;
  @Autowired protected MovableClock clock;
  @Autowired protected DSLContext sql;

  @DynamicPropertySource
  static void standIns(DynamicPropertyRegistry registry) {
    database = SharedPostgres.newDatabase();
    StandIns.registerDatabase(registry, database);
    StandIns.registerSlack(registry, slack);
    StandIns.registerGitHub(registry, gitHub);
    StandIns.registerModel(registry);
    StandIns.registerTypeSafe(registry);
  }

  @BeforeEach
  void resetStandIns() {
    slack.reset();
    gitHub.reset();
    clock.reset();
    work.reset();
    sql.execute(
        "TRUNCATE repodesk.delivery, repodesk.spending, repodesk.cap_notice, repodesk.feedback");
    modelCircuitBreaker.reset();
    SharedWireMock.server().resetAll();
    SharedWireMock.server()
        .stubFor(post(MESSAGES_PATH).willReturn(okJson(findsNothing("the answer"))));
    jev.decides("ignore");
  }

  protected void alreadySpent(String usd) {
    sql.execute(
        "INSERT INTO repodesk.spending VALUES ({0}, {1}) ON CONFLICT (day) DO UPDATE SET usd = {1}",
        DSL.val(LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC)),
        DSL.val(new BigDecimal(usd)));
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
        .at("/content/0/text")
        .asString();
  }

  protected void awaitScreened(int count) {
    jev.awaitRequests(count);
    work.awaitDone();
  }

  protected void finishWorkBeforeGoingOn() {
    work.finishWorkBeforeGoingOn();
  }

  protected void awaitHandled() {
    work.awaitDone(slack.eventsSent());
  }

  protected void awaitDone(String message) {
    slack.awaitAction(unreacted(CHANNEL, message, WORKING));
    work.awaitDone();
  }

  private String replyTo(String message, String thread, String event) {
    var before = slack.actions().size();
    slack.send(event);
    awaitDone(message);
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
