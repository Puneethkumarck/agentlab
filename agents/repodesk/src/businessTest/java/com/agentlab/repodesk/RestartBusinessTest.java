package com.agentlab.repodesk;

import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.findsNothing;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.CHANNEL;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.OTHER_MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.PARENT;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.WORKING;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.mention;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.mentionInThread;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.question;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.reaction;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.threadMessage;
import static com.agentlab.repodesk.test.slack.SlackAction.acknowledged;
import static com.agentlab.repodesk.test.slack.SlackAction.replied;
import static com.agentlab.repodesk.test.slack.SlackAction.unreacted;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.repodesk.test.config.MovableClock;
import com.agentlab.repodesk.test.config.StartedAgent;
import com.agentlab.repodesk.test.github.StandInGitHub;
import com.agentlab.repodesk.test.slack.SlackAction;
import com.agentlab.repodesk.test.slack.StandInSlack;
import com.agentlab.repodesk.test.typesafe.JevStubs;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.jooq.DSLContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class RestartBusinessTest {

  private static final String ANNA = "U0ANNA001";
  private static final String ASKED = "Where is the order limit?";
  private static final String REPLY = "I could not find this in acme/shop: the answer";
  private static final Duration LONG = Duration.ofSeconds(30);
  private static final SlackAction ANSWER = replied(CHANNEL, MESSAGE, REPLY);
  private static final SlackAction DONE = unreacted(CHANNEL, MESSAGE, WORKING);

  private final StandInSlack slack = StandInSlack.start();
  private final StandInGitHub gitHub = StandInGitHub.start();
  private final TestDatabase database = SharedPostgres.newDatabase();
  private final MovableClock clock = new MovableClock(Instant.parse("2026-03-05T08:00:00Z"));
  private final AnthropicStubs anthropic = new AnthropicStubs(SharedWireMock.server());
  private final JevStubs jev = new JevStubs(SharedWireMock.server());

  private StartedAgent agent;

  @BeforeEach
  void startAgent() {
    SharedWireMock.server().resetAll();
    anthropic.stubConversation(findsNothing("the answer"));
    jev.decides("ignore");
    slack.putThread(MESSAGE, List.of(threadMessage(MESSAGE, ANNA, ASKED)));
    agent = StartedAgent.start(database, slack, gitHub, clock);
  }

  @AfterEach
  void stopAll() {
    agent.close();
    slack.close();
    gitHub.close();
  }

  @Test
  void shouldAnswerAMentionItWasWorkingOnWhenItStopped() {
    // given
    anthropic.stubSlowConversation(LONG, findsNothing("too late"));
    slack.send(mention(MESSAGE, ASKED));
    anthropic.awaitRequests(1);
    agent.close();
    var before = slack.actions();
    SharedWireMock.server().resetScenarios();
    anthropic.stubConversation(findsNothing("the answer"));
    agent = StartedAgent.start(database, slack, gitHub, clock);

    // when
    slack.awaitAction(DONE);

    // then
    assertThat(before).noneMatch(action -> action.kind() == SlackAction.Kind.REPLIED);
    assertThat(slack.actions())
        .filteredOn(action -> action.kind() == SlackAction.Kind.REPLIED)
        .containsExactly(ANSWER);
  }

  @Test
  void shouldScreenAMessageAgainWhenItStoppedDuringTheScreening() {
    // given
    jev.holdsBack(LONG);
    slack.send(question(MESSAGE, ASKED));
    jev.awaitRequests(1);
    agent.close();
    jev.decides("answer");
    agent = StartedAgent.start(database, slack, gitHub, clock);

    // when
    slack.awaitAction(DONE);

    // then
    assertThat(slack.actions()).containsOnlyOnce(ANSWER);
  }

  @Test
  void shouldAnswerAnAcceptedOfferItWasWorkingOnWhenItStopped() {
    // given
    jev.decides("offer");
    slack.send(question(MESSAGE, ASKED));
    slack.awaitAction(SlackAction.reacted(CHANNEL, MESSAGE, "eyes"));
    agent.work().awaitDone();
    anthropic.stubSlowConversation(LONG, findsNothing("too late"));
    slack.send(reaction("eyes", ANNA, MESSAGE));
    anthropic.awaitRequests(1);
    agent.close();
    SharedWireMock.server().resetScenarios();
    anthropic.stubConversation(findsNothing("the answer"));
    agent = StartedAgent.start(database, slack, gitHub, clock);

    // when
    slack.awaitAction(DONE);

    // then
    assertThat(slack.actions()).containsOnlyOnce(ANSWER);
    assertThat(jev.requests()).hasSize(1);
  }

  @Test
  void shouldNotAnswerAMessageDeletedWhileItWasStopped() {
    // given
    anthropic.stubSlowConversation(LONG, findsNothing("too late"));
    slack.send(mention(MESSAGE, ASKED));
    anthropic.awaitRequests(1);
    agent.close();
    slack.putThread(MESSAGE, List.of());
    agent = StartedAgent.start(database, slack, gitHub, clock);

    // when
    slack.awaitAction(DONE);

    // then
    assertThat(slack.actions()).noneMatch(action -> action.kind() == SlackAction.Kind.REPLIED);
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @Test
  void shouldLeaveFinishedWorkAndADeliveryOfItAlone() {
    // given
    slack.send(mention(MESSAGE, ASKED));
    slack.awaitAction(DONE);
    agent.close();
    var before = slack.actions();
    agent = StartedAgent.start(database, slack, gitHub, clock);
    var again = slack.send(mention(MESSAGE, ASKED));
    slack.awaitAction(acknowledged(again));

    // when
    agent.work().awaitDone();

    // then
    assertThat(slack.actions()).startsWith(before.toArray(SlackAction[]::new));
    assertThat(slack.actions()).hasSize(before.size() + 1);
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @Test
  void shouldNotAnswerAgainWhenTheReplyWasPostedButNotRecorded() {
    // given
    slack.holdReplyTo(MESSAGE);
    slack.send(mention(MESSAGE, ASKED));
    slack.awaitHeld(MESSAGE);
    SharedPostgres.disconnect(database);
    slack.finishReplyTo(MESSAGE);
    agent.work().awaitDone();
    agent.close();
    SharedPostgres.reconnect(database);
    agent = StartedAgent.start(database, slack, gitHub, clock);

    // when
    slack.awaitActions(DONE, 2);

    // then
    assertThat(slack.actions()).containsOnlyOnce(ANSWER);
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @Test
  void shouldAnswerAQuestionWhoseThreadHoldsTheReplyToAnotherOne() {
    // given
    slack.putThread(
        PARENT,
        List.of(
            threadMessage(MESSAGE, ANNA, ASKED), threadMessage(OTHER_MESSAGE, ANNA, "And now?")));
    anthropic.stubSlowConversation(LONG, findsNothing("too late"));
    slack.send(mentionInThread(MESSAGE, PARENT));
    anthropic.awaitRequests(1);
    SharedWireMock.server().resetScenarios();
    anthropic.stubConversation(findsNothing("the answer"));
    slack.send(mentionInThread(OTHER_MESSAGE, PARENT));
    slack.awaitAction(unreacted(CHANNEL, OTHER_MESSAGE, WORKING));
    agent.close();
    SharedWireMock.server().resetScenarios();
    agent = StartedAgent.start(database, slack, gitHub, clock);

    // when
    slack.awaitAction(DONE);

    // then
    assertThat(slack.actions())
        .filteredOn(action -> action.kind() == SlackAction.Kind.REPLIED)
        .containsExactly(replied(CHANNEL, PARENT, REPLY), replied(CHANNEL, PARENT, REPLY));
  }

  @Test
  void shouldTryAgainAtTheNextStartWhenTheThreadCannotBeRead(CapturedOutput output) {
    // given
    anthropic.stubSlowConversation(LONG, findsNothing("too late"));
    slack.send(mention(MESSAGE, ASKED));
    anthropic.awaitRequests(1);
    agent.close();
    SharedWireMock.server().resetScenarios();
    anthropic.stubConversation(findsNothing("the answer"));
    slack.refuseOnce(StandInSlack.READ_THREAD, "missing_scope");
    agent = StartedAgent.start(database, slack, gitHub, clock);
    slack.awaitUsed();
    agent.work().awaitDone(1);
    agent.close();
    var before = slack.actions();
    agent = StartedAgent.start(database, slack, gitHub, clock);

    // when
    slack.awaitAction(DONE);

    // then
    assertThat(before).noneMatch(action -> action.kind() == SlackAction.Kind.REPLIED);
    assertThat(slack.actions()).containsOnlyOnce(ANSWER);
    assertThat(output.getAll()).contains("AGL-RPD-0201 Slack refused a call");
  }

  @ParameterizedTest
  @CsvSource({"23, 1", "25, 0"})
  void shouldKeepAnOfferForADayAcrossARestart(int hours, int replies) {
    // given
    jev.decides("offer");
    slack.send(question(MESSAGE, ASKED));
    slack.awaitAction(SlackAction.reacted(CHANNEL, MESSAGE, "eyes"));
    agent.work().awaitDone();
    agent.close();
    clock.advance(Duration.ofHours(hours));
    agent = StartedAgent.start(database, slack, gitHub, clock);
    slack.awaitAction(acknowledged(slack.send(reaction("eyes", ANNA, MESSAGE))));

    // when
    agent.work().awaitDone(2);

    // then
    assertThat(slack.actions()).filteredOn(ANSWER::equals).hasSize(replies);
  }

  @Test
  void shouldHoldBackAPickedUpQuestionOnceTheCapIsReached() {
    // given
    anthropic.stubSlowConversation(LONG, findsNothing("too late"));
    slack.send(mention(MESSAGE, ASKED));
    anthropic.awaitRequests(1);
    agent
        .context()
        .getBean(DSLContext.class)
        .execute("INSERT INTO repodesk.spending VALUES ('2026-03-05', 5)");
    agent.close();
    agent = StartedAgent.start(database, slack, gitHub, clock);
    slack.awaitAction(DONE);
    agent.close();
    agent = StartedAgent.start(database, slack, gitHub, clock);
    slack.awaitAction(acknowledged(slack.send(mention(OTHER_MESSAGE, ASKED))));
    slack.awaitAction(acknowledged(slack.send(question("1766142070.000300", ASKED))));

    // when
    agent.work().awaitDone(2);

    // then
    assertThat(slack.actions())
        .filteredOn(action -> action.kind() == SlackAction.Kind.REPLIED)
        .containsExactly(
            replied(
                CHANNEL,
                MESSAGE,
                "I have spent what I may spend in one day, so I read and answer nothing more until"
                    + " 00:00 UTC. Please ask again then."));
    assertThat(anthropic.messageRequests()).hasSize(1);
    assertThat(jev.requests()).isEmpty();
  }
}
