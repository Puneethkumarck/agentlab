package com.agentlab.repodesk;

import static com.agentlab.platform.slack.test.SlackAction.acknowledged;
import static com.agentlab.platform.slack.test.SlackAction.reacted;
import static com.agentlab.platform.slack.test.SlackAction.replied;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.findsNothing;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.readsFile;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.CHANNEL;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.OTHER_MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.mention;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.question;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.reaction;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.threadMessage;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.slack.test.SlackAction;
import com.agentlab.platform.slack.test.StandInSlack;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;

class DailyCapBusinessTest extends SlackBusinessTest {

  private static final String ANNA = "U0ANNA001";
  private static final String ASKED = "Where is the order limit?";
  private static final String OTHER_CHANNEL = "C0OTHER001";
  private static final String NOTICE =
      "I have spent what I may spend in one day, so I read and answer nothing more until 00:00 UTC."
          + " Please ask again then.";
  private static final Duration UNTIL_MIDNIGHT = Duration.ofHours(16);

  @Test
  void shouldAddUpWhatAScreeningAndItsAnswerCost() {
    // given
    jev.decides("answer");
    slack.send(question(MESSAGE, ASKED));

    // when
    awaitDone(MESSAGE);

    // then
    assertThat(
            sql.fetch("SELECT day::text || ' ' || usd::text FROM repodesk.spending")
                .getValues(0, String.class))
        .containsExactly("2026-03-05 0.000821");
  }

  @Test
  void shouldTellTheFirstWhoAsksAndThenStaySilent() {
    // given
    alreadySpent("5");
    var first = slack.send(mention(MESSAGE));
    awaitHandled();
    var second = slack.send(mention(OTHER_MESSAGE));

    // when
    awaitHandled();

    // then
    assertThat(slack.actions())
        .containsExactly(
            acknowledged(first), replied(CHANNEL, MESSAGE, NOTICE), acknowledged(second));
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldTellEachChannelWhereSomeoneAsks() {
    // given
    alreadySpent("5");
    slack.send(mention(MESSAGE));
    slack.send(mention(MESSAGE).replace(CHANNEL, OTHER_CHANNEL));

    // when
    awaitHandled();

    // then
    assertThat(slack.actions())
        .containsOnlyOnce(
            replied(CHANNEL, MESSAGE, NOTICE), replied(OTHER_CHANNEL, MESSAGE, NOTICE));
  }

  @Test
  void shouldNeitherScreenNorTellAfterAMessageWithoutAMention() {
    // given
    alreadySpent("5");
    jev.decides("answer");
    var sent = slack.send(question(MESSAGE, ASKED));

    // when
    awaitHandled();

    // then
    assertThat(slack.actions()).containsExactly(acknowledged(sent));
    assertThat(jev.requests()).isEmpty();
  }

  @Test
  void shouldFinishTheAnswerThatReachesTheCap() {
    // given
    alreadySpent("4.9999");
    slack.holdReplyTo(MESSAGE);
    slack.send(mention(MESSAGE));
    slack.awaitHeld(MESSAGE);
    slack.send(mention(OTHER_MESSAGE));
    slack.awaitAction(replied(CHANNEL, OTHER_MESSAGE, NOTICE));
    slack.finishReplyTo(MESSAGE);

    // when
    awaitHandled();

    // then
    assertThat(slack.actions()).contains(replied(CHANNEL, MESSAGE, REPLY));
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @Test
  void shouldTellWhoeverAsksWithTheScreeningThatReachesTheCap() {
    // given
    alreadySpent("4.99999");
    jev.decides("answer");
    slack.send(question(MESSAGE, ASKED));

    // when
    awaitHandled();

    // then
    assertThat(slack.actions()).last().isEqualTo(replied(CHANNEL, MESSAGE, NOTICE));
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldAnswerAndScreenAgainOnTheNextUtcDay() {
    // given
    alreadySpent("5");
    slack.send(mention(MESSAGE));
    awaitHandled();
    clock.advance(UNTIL_MIDNIGHT);
    slack.send(mention(OTHER_MESSAGE));
    awaitDone(OTHER_MESSAGE);
    slack.send(question("1766142070.000300", ASKED));

    // when
    awaitHandled();

    // then
    assertThat(slack.actions()).contains(replied(CHANNEL, OTHER_MESSAGE, REPLY));
    assertThat(jev.requests()).hasSize(1);
  }

  @Test
  void shouldTellAgainWhenTheCapIsReachedOnTheNextDayToo() {
    // given
    alreadySpent("5");
    slack.send(mention(MESSAGE));
    awaitHandled();
    clock.advance(UNTIL_MIDNIGHT);
    alreadySpent("5");
    slack.send(mention(OTHER_MESSAGE));

    // when
    awaitHandled();

    // then
    assertThat(slack.actions()).last().isEqualTo(replied(CHANNEL, OTHER_MESSAGE, NOTICE));
  }

  @Test
  void shouldTellTheNextOneWhenSlackRefusesTheNotice() {
    // given
    alreadySpent("5");
    slack.refuseOnce(StandInSlack.POST_MESSAGE, "is_archived");
    slack.send(mention(MESSAGE));
    awaitHandled();
    slack.send(mention(OTHER_MESSAGE));

    // when
    awaitHandled();

    // then
    assertThat(slack.actions())
        .filteredOn(action -> action.kind() == SlackAction.Kind.REPLIED)
        .containsExactly(replied(CHANNEL, OTHER_MESSAGE, NOTICE));
  }

  @Test
  void shouldKeepAnOfferOpenUntilTheNextDay() {
    // given
    slack.putThread(MESSAGE, List.of(threadMessage(MESSAGE, ANNA, ASKED)));
    jev.decides("offer");
    slack.send(question(MESSAGE, ASKED));
    awaitHandled();
    alreadySpent("5");
    var early = slack.send(reaction("eyes", ANNA, MESSAGE));
    awaitHandled();
    var before = slack.actions();
    clock.advance(UNTIL_MIDNIGHT);
    slack.send(reaction("eyes", ANNA, MESSAGE));

    // when
    awaitDone(MESSAGE);

    // then
    assertThat(before).endsWith(reacted(CHANNEL, MESSAGE, "eyes"), acknowledged(early));
    assertThat(slack.actions()).containsOnlyOnce(replied(CHANNEL, MESSAGE, REPLY));
  }

  @Test
  void shouldGoOnWithARunWhoseFirstStepReachesTheCap() {
    // given
    alreadySpent("4.9999");
    anthropic.stubConversation(readsFile("README.md"), findsNothing("the answer"));
    slack.send(mention(MESSAGE));

    // when
    awaitDone(MESSAGE);

    // then
    assertThat(slack.actions()).contains(replied(CHANNEL, MESSAGE, REPLY));
    assertThat(anthropic.messageRequests()).hasSize(2);
  }
}
