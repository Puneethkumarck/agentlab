package com.agentlab.repodesk;

import static com.agentlab.platform.slack.test.SlackAction.acknowledged;
import static com.agentlab.platform.slack.test.SlackAction.reacted;
import static com.agentlab.platform.slack.test.SlackAction.replied;
import static com.agentlab.platform.slack.test.SlackAction.unreacted;
import static com.agentlab.platform.slack.test.StandInSlack.AGENT_USER;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.CHANNEL;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.OTHER_MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.PARENT;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.WORKING;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.question;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.questionInThread;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.reaction;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.reactionToAFile;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.threadMessage;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.slack.test.SlackAction;
import com.agentlab.platform.slack.test.StandInSlack;

import java.time.Duration;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class OfferBusinessTest extends SlackBusinessTest {

  private static final String EYES = "eyes";
  private static final String ANNA = "U0ANNA001";
  private static final String BEN = "U0BEN0002";
  private static final String UNSURE = "I wonder where the order limit lives";
  private static final SlackAction OFFER = reacted(CHANNEL, MESSAGE, EYES);

  static Stream<String> notAccepting() {
    return Stream.of(
        reaction(EYES, AGENT_USER, MESSAGE),
        reaction("thumbsup", ANNA, MESSAGE),
        reaction(EYES, ANNA, OTHER_MESSAGE),
        reactionToAFile(EYES));
  }

  @BeforeEach
  void offerOnEveryMessage() {
    jev.decides("offer");
    slack.putThread(MESSAGE, List.of(threadMessage(MESSAGE, BEN, UNSURE)));
  }

  @Test
  void shouldAddEyesAndNoTextWhenUnsure() {
    // given
    var envelope = slack.send(question(MESSAGE, UNSURE));

    // when
    awaitScreened(1);

    // then
    assertThat(slack.actions()).containsExactly(acknowledged(envelope), OFFER);
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldAnswerInTheThreadWhenSomeoneAddsEyesToo() {
    // given
    var asked = slack.send(question(MESSAGE, UNSURE));
    awaitScreened(1);
    var accepted = slack.send(reaction(EYES, ANNA, MESSAGE));

    // when
    awaitDone(MESSAGE);

    // then
    assertThat(slack.actions())
        .containsExactly(
            acknowledged(asked),
            OFFER,
            acknowledged(accepted),
            reacted(CHANNEL, MESSAGE, WORKING),
            replied(CHANNEL, MESSAGE, REPLY),
            unreacted(CHANNEL, MESSAGE, WORKING));
    assertThat(userMessage(0)).contains(UNSURE);
  }

  @Test
  void shouldAnswerOnceHoweverManyPeopleAddEyes() {
    // given
    slack.send(question(MESSAGE, UNSURE));
    awaitScreened(1);
    slack.send(reaction(EYES, ANNA, MESSAGE));
    slack.send(reaction(EYES, BEN, MESSAGE));
    awaitDone(MESSAGE);
    slack.send(reaction(EYES, "U0CARL003", MESSAGE));

    // when
    awaitHandled();

    // then
    assertThat(slack.actions()).containsOnlyOnce(replied(CHANNEL, MESSAGE, REPLY));
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @Test
  void shouldAnswerAnOfferInAThreadWithTheMessagesBeforeIt() {
    // given
    slack.putThread(
        PARENT,
        List.of(
            threadMessage(PARENT, ANNA, "The limit is 40."), threadMessage(MESSAGE, BEN, UNSURE)));
    slack.send(questionInThread(MESSAGE, PARENT, BEN, UNSURE));
    awaitScreened(1);
    slack.send(reaction(EYES, ANNA, MESSAGE));

    // when
    awaitDone(MESSAGE);

    // then
    assertThat(slack.actions()).contains(replied(CHANNEL, PARENT, REPLY));
    assertThat(userMessage(0)).contains("The limit is 40.", UNSURE);
  }

  @ParameterizedTest
  @MethodSource("notAccepting")
  void shouldKeepTheOfferOpenUntilAPersonAddsEyesToIt(String event) {
    // given
    slack.send(question(MESSAGE, UNSURE));
    awaitScreened(1);
    var ignored = slack.send(event);
    awaitHandled();
    var before = slack.actions();
    slack.send(reaction(EYES, ANNA, MESSAGE));

    // when
    awaitDone(MESSAGE);

    // then
    assertThat(before).hasSize(3).last().isEqualTo(acknowledged(ignored));
    assertThat(slack.actions()).containsOnlyOnce(replied(CHANNEL, MESSAGE, REPLY));
  }

  @Test
  void shouldNotAnswerAnOfferOlderThanADay() {
    // given
    slack.send(question(MESSAGE, UNSURE));
    awaitScreened(1);
    clock.advance(Duration.ofHours(24).plusSeconds(1));
    var late = slack.send(reaction(EYES, ANNA, MESSAGE));

    // when
    awaitHandled();

    // then
    assertThat(slack.actions()).last().isEqualTo(acknowledged(late));
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldAnswerTheTextAsItStandsWhenTheOfferIsAccepted() {
    // given
    slack.send(question(MESSAGE, UNSURE));
    awaitScreened(1);
    slack.putThread(MESSAGE, List.of(threadMessage(MESSAGE, BEN, "Where is the basket limit?")));
    slack.send(reaction(EYES, ANNA, MESSAGE));

    // when
    awaitDone(MESSAGE);

    // then
    assertThat(userMessage(0)).contains("Where is the basket limit?").doesNotContain(UNSURE);
  }

  @Test
  void shouldNotReplyWhenTheMessageIsGone() {
    // given
    slack.send(question(MESSAGE, UNSURE));
    awaitScreened(1);
    slack.putThread(MESSAGE, List.of());
    var accepted = slack.send(reaction(EYES, ANNA, MESSAGE));

    // when
    awaitDone(MESSAGE);

    // then
    assertThat(slack.actions())
        .endsWith(
            acknowledged(accepted),
            reacted(CHANNEL, MESSAGE, WORKING),
            unreacted(CHANNEL, MESSAGE, WORKING));
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldMakeNoOfferWhenSlackRefusesTheEyes(CapturedOutput output) {
    // given
    slack.refuseOnce(StandInSlack.ADD_REACTION, "no_permission");
    var asked = slack.send(question(MESSAGE, UNSURE));
    awaitScreened(1);
    var late = slack.send(reaction(EYES, ANNA, MESSAGE));

    // when
    awaitHandled();

    // then
    assertThat(slack.actions()).containsExactly(acknowledged(asked), acknowledged(late));
    assertThat(output.getAll()).contains("AGL-RPD-0201 Slack refused a call");
  }

  @Test
  void shouldAnswerWhenTheEyesWereAddedButSlacksAnswerWasLost() {
    // given
    slack.loseAnswerOnce(StandInSlack.ADD_REACTION);
    slack.send(question(MESSAGE, UNSURE));
    awaitScreened(1);
    slack.send(reaction(EYES, ANNA, MESSAGE));

    // when
    awaitDone(MESSAGE);

    // then
    assertThat(slack.actions()).contains(OFFER, replied(CHANNEL, MESSAGE, REPLY));
  }

  @Test
  void shouldReplyWhyWhenTheAcceptedMessageCannotBeRead() {
    // given
    slack.send(question(MESSAGE, UNSURE));
    awaitScreened(1);
    slack.refuseOnce(StandInSlack.READ_THREAD, "missing_scope");
    slack.send(reaction(EYES, ANNA, MESSAGE));

    // when
    awaitDone(MESSAGE);

    // then
    assertThat(slack.actions()).contains(replied(CHANNEL, MESSAGE, THREAD_UNREAD));
    assertThat(anthropic.messageRequests()).isEmpty();
  }
}
