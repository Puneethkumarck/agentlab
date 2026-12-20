package com.agentlab.repodesk;

import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.CHANNEL;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.OTHER_MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.PARENT;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.mention;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.mentionInThread;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.reaction;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.reactionRemoved;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.threadMessage;
import static com.agentlab.repodesk.test.slack.SlackAction.acknowledged;
import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.MeterRegistry;

import java.util.List;

import org.jooq.impl.DSL;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.client.RestClient;

class FeedbackBusinessTest extends SlackBusinessTest {

  private static final String ANNA = "U0ANNA001";
  private static final String BEN = "U0BEN0002";
  private static final String THUMBS =
      "SELECT f.thumb || ' ' || (f.run_id = d.run_id)::text FROM repodesk.feedback f"
          + " JOIN repodesk.delivery d ON d.reply_ts = f.reply_ts ORDER BY f.person";

  @Autowired private MeterRegistry meters;
  @LocalServerPort private int port;

  @Test
  void shouldSaveThumbsBesideTheRunAndShowNothingInTheChannel() {
    // given
    replyTo("Where is the limit?");
    var before = slack.actions();
    var up = slack.send(reaction("+1::skin-tone-3", ANNA, slack.lastReply()));
    awaitHandled();
    var down = slack.send(reaction("-1", BEN, slack.lastReply()));

    // when
    awaitHandled();

    // then
    assertThat(sql.fetch(THUMBS).getValues(0, String.class))
        .containsExactly("UP true", "DOWN true");
    assertThat(slack.actions())
        .hasSize(before.size() + 2)
        .endsWith(acknowledged(up), acknowledged(down));
  }

  @Test
  void shouldShowInTheMetricWhatIsThereNow() {
    // given
    replyTo("Where is the limit?");
    slack.send(reaction("-1", ANNA, slack.lastReply()));
    slack.send(reaction("-1", BEN, slack.lastReply()));
    slack.send(reaction("-1", BEN, slack.lastReply()));
    awaitHandled();
    var gauge = meters.get("agentlab.feedback").tag("thumb", "down").gauge();
    var before = gauge.value();
    slack.send(reactionRemoved("-1", BEN, slack.lastReply()));

    // when
    awaitHandled();

    // then
    assertThat(before).isEqualTo(2);
    assertThat(gauge.value()).isEqualTo(1);
  }

  @Test
  void shouldNotSaveAThumbOnAnythingButAnAnswer() {
    // given
    alreadySpent("5");
    slack.send(mention(MESSAGE));
    awaitHandled();
    slack.send(reaction("-1", ANNA, slack.lastReply()));
    slack.send(reaction("-1", ANNA, MESSAGE));

    // when
    awaitHandled();

    // then
    assertThat(sql.fetch(THUMBS)).isEmpty();
  }

  @Test
  void shouldListTheAnswersWithAThumbsDownWithoutTextOrPeople() {
    // given
    replyTo("Where is the zanzibar limit?");
    slack.send(reaction("+1", ANNA, slack.lastReply()));
    slack.putThread(PARENT, List.of(threadMessage(PARENT, ANNA, "The limit is 40.")));
    slack.send(mentionInThread(OTHER_MESSAGE, PARENT));
    awaitDone(OTHER_MESSAGE);
    var reply = slack.lastReply();
    slack.send(reaction("-1", ANNA, reply));
    slack.send(reaction("-1", BEN, reply));
    awaitHandled();
    var run =
        sql.fetchValue(
            "SELECT run_id::text FROM repodesk.delivery WHERE reply_ts = {0}", DSL.val(reply));

    // when
    var list =
        RestClient.create("http://localhost:" + port)
            .get()
            .uri("/actuator/downvotes")
            .retrieve()
            .body(String.class);

    // then
    assertThat(list)
        .startsWith(
            "2026-03-05 08:00 UTC  👎 2\n  thread https://acme.slack.com/archives/"
                + CHANNEL
                + "/p"
                + reply.replace(".", "")
                + "?thread_ts="
                + PARENT
                + "&cid="
                + CHANNEL
                + "\n  trace  http://localhost:3000/explore?")
        .contains(String.valueOf(run))
        .containsOnlyOnce("thread https")
        .doesNotContain("zanzibar", "limit", ANNA, BEN);
  }

  @Test
  void shouldSayThatThereIsNothingToList() {
    // when
    var list =
        RestClient.create("http://localhost:" + port)
            .get()
            .uri("/actuator/downvotes")
            .retrieve()
            .body(String.class);

    // then
    assertThat(list).isEqualTo("No answer has a 👎.\n");
  }
}
