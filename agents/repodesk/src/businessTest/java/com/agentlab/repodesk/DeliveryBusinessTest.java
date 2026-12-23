package com.agentlab.repodesk;

import static com.agentlab.platform.slack.test.SlackAction.acknowledged;
import static com.agentlab.platform.slack.test.SlackAction.reacted;
import static com.agentlab.platform.slack.test.SlackAction.replied;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.findsNothing;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.CHANNEL;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.OTHER_MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.WORKING;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.mention;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.question;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.agentlab.platform.slack.test.SlackAction;
import com.agentlab.platform.test.postgres.SharedPostgres;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class DeliveryBusinessTest extends SlackBusinessTest {

  private static final String SECRET_WORD = "zanzibar";

  @Test
  void shouldAnswerAMentionDeliveredTwiceAtOnceOnce() {
    // given
    var first = slack.send(mention(MESSAGE));
    var second = slack.send(mention(MESSAGE));

    // when
    awaitHandled();

    // then
    assertThat(slack.actions()).contains(acknowledged(first), acknowledged(second));
    assertThat(slack.actions()).containsOnlyOnce(replied(CHANNEL, MESSAGE, REPLY));
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @Test
  void shouldOnlyAcknowledgeAMentionItAnsweredBefore() {
    // given
    slack.send(mention(MESSAGE));
    awaitDone(MESSAGE);
    var again = slack.send(mention(MESSAGE));

    // when
    awaitHandled();

    // then
    assertThat(slack.actions()).last().isEqualTo(acknowledged(again));
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @Test
  void shouldScreenAMessageDeliveredTwiceOnce() {
    // given
    slack.send(question(MESSAGE, "I had pasta today"));
    slack.send(question(MESSAGE, "I had pasta today"));

    // when
    awaitHandled();

    // then
    assertThat(jev.requests()).hasSize(1);
  }

  @Test
  void shouldAnswerAMentionThatComesAgainOnceTheDatabaseIsBack(CapturedOutput output) {
    // given
    SharedPostgres.disconnect(database);
    var lost = slack.send(mention(MESSAGE));
    await()
        .atMost(Duration.ofSeconds(15))
        .until(() -> output.getAll().contains("AGL-RPD-0205 Postgres did not answer"));
    var before = slack.actions();
    SharedPostgres.reconnect(database);
    slack.sendUntilAcknowledged(mention(MESSAGE));

    // when
    awaitDone(MESSAGE);

    // then
    assertThat(before).isEmpty();
    assertThat(slack.actions())
        .doesNotContain(acknowledged(lost))
        .containsOnlyOnce(replied(CHANNEL, MESSAGE, REPLY));
  }

  @Test
  void shouldReplyAllTheSameWhenTheDatabaseGoesAwayDuringTheWork(CapturedOutput output) {
    // given
    slack.holdReplyTo(MESSAGE);
    slack.send(mention(MESSAGE));
    slack.awaitAction(reacted(CHANNEL, MESSAGE, WORKING));
    slack.awaitHeld(MESSAGE);
    SharedPostgres.disconnect(database);
    slack.finishReplyTo(MESSAGE);

    // when
    awaitDone(MESSAGE);

    // then
    SharedPostgres.reconnect(database);
    assertThat(slack.actions()).contains(replied(CHANNEL, MESSAGE, REPLY));
    assertThat(output.getAll())
        .contains("Status not saved channel=" + CHANNEL + " message=" + MESSAGE);
  }

  @Test
  void shouldStoreNoTextOfAMessageAReplyOrAFailure() {
    // given
    anthropic.stubConversation(findsNothing(SECRET_WORD));
    slack.send(mention(MESSAGE, "where is the " + SECRET_WORD + "?"));
    awaitDone(MESSAGE);
    anthropic.stubFailure(400);
    slack.send(mention(OTHER_MESSAGE, "and the other " + SECRET_WORD + "?"));
    awaitDone(OTHER_MESSAGE);
    jev.decides("offer");
    slack.send(question("1766142070.000300", "I wonder about the " + SECRET_WORD));
    jev.awaitRequests(1);
    awaitHandled();
    jev.decides("ignore");
    slack.send(question("1766142080.000400", "The " + SECRET_WORD + " was nice"));
    awaitHandled();

    // when
    var rows =
        sql.fetch("SELECT status, d::text AS line FROM repodesk.delivery d ORDER BY message_ts");

    // then
    assertThat(slack.actions())
        .filteredOn(action -> action.kind() == SlackAction.Kind.REPLIED)
        .anyMatch(action -> action.value().contains(SECRET_WORD));
    assertThat(rows.getValues("status", String.class))
        .containsExactly("ANSWERED", "FAILED", "OFFERED", "IGNORED");
    assertThat(rows.getValues("line", String.class))
        .allMatch(line ->
            line.matches(
                "\\(C123ABC456,[0-9.]+,(MENTION|MESSAGE),,[A-Z]+,[0-9.]*,[0-9a-f-]*(,(\"[0-9: .+-]+\")?){3}\\)"));
  }
}
