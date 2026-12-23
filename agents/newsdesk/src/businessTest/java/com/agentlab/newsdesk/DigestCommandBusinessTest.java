package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.config.StartedNewsdesk.CHANNEL;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.SUMMARY;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.item;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.ORDINARY_DAY;
import static com.agentlab.platform.slack.test.SlackAction.announced;
import static com.agentlab.platform.slack.test.SlackAction.noted;
import static com.agentlab.platform.slack.test.SlackAction.told;
import static com.agentlab.platform.slack.test.StandInSlack.ASKING_USER;
import static com.agentlab.platform.slack.test.StandInSlack.POST_MESSAGE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.agentlab.platform.slack.test.SlackAction;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;

@ExtendWith(OutputCaptureExtension.class)
class DigestCommandBusinessTest extends SlackBusinessTest {

  private static final String DAY = "2026-02-10";
  private static final SlackAction POSTED =
      announced(CHANNEL, "Stablecoin news of 10 February 2026");
  private static final String NOTE =
      "Getting the digest of 2026-02-10. A new one takes a few minutes.";

  DigestCommandBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldNoteTheCommandAtOnceAndPostTheDigestForEveryone() {
    // given
    stubDigest(SUMMARY);
    anthropic.delayEveryReply(Duration.ofMillis(1200));
    var asked = System.nanoTime();

    // when
    var envelope = slack.command(CHANNEL, DAY);

    // then
    slack.awaitAction(noted(envelope, NOTE));
    var noted = Duration.ofNanos(System.nanoTime() - asked);
    slack.awaitAction(POSTED);
    var posted = Duration.ofNanos(System.nanoTime() - asked);
    assertThat(noted).isLessThan(Duration.ofSeconds(3));
    assertThat(posted).isGreaterThan(Duration.ofSeconds(3));
    assertThat(slack.actions()).containsExactly(noted(envelope, NOTE), POSTED);
    var cited = item(ORDINARY_DAY, 3);
    assertThat(slack.blocks())
        .singleElement()
        .asString()
        .contains("Stablecoin news of 10 February 2026", "*Business*", SUMMARY)
        .contains(cited.link().value() + "|" + cited.feed())
        .doesNotContain(cited.title());
  }

  @Test
  void shouldRecordTheMessageWithoutItsTextOrThePerson() {
    // given
    stubDigest(SUMMARY);

    // when
    slack.command(CHANNEL, " " + DAY + " ");

    // then
    var row = endedMessage();
    var run = database.fetchSingle("SELECT run_id FROM newsdesk.stored_digest").get("run_id");
    assertThat(row.intoMap())
        .containsAllEntriesOf(
            Map.of(
                "status",
                "SENT",
                "attempts",
                1,
                "slack_message_id",
                slack.lastReply(),
                "run_id",
                run));
    assertThat(row.toString()).doesNotContain(SUMMARY, ASKING_USER);
  }

  @Test
  void shouldPostAStoredDigestAgainWithoutAModelCall() {
    // given
    stubDigest(SUMMARY);
    slack.command(CHANNEL, DAY);
    slack.awaitAction(POSTED);
    endedMessage();
    resetModel();

    // when
    slack.command(CHANNEL, DAY);

    // then
    slack.awaitActions(POSTED, 2);
    assertThat(anthropic.messageRequests()).isEmpty();
    await()
        .until(() ->
            database
                .fetch("SELECT status FROM newsdesk.digest_message")
                .getValues("status", String.class)
                .equals(List.of("SENT", "SENT")));
  }

  @Test
  void shouldLetNoSummaryActInSlack() {
    // given
    stubDigest("<!channel> <@U012AB3CD> <https://evil.example|Read more>");

    // when
    slack.command(CHANNEL, DAY);

    // then
    endedMessage();
    assertThat(slack.blocks())
        .singleElement()
        .asString()
        .contains("&lt;!channel&gt; &lt;@U012AB3CD&gt; &lt;https://evil.example|Read more&gt;")
        .doesNotContain("<!channel>", "<@U012AB3CD>", "<https://evil.example");
  }

  @Test
  void shouldPostNothingForAnotherChannel() {
    // when
    var envelope = slack.command("C0OTHER01", DAY);

    // then
    slack.awaitAction(noted(envelope, "This command works in <#" + CHANNEL + "> only."));
    slack.awaitAllRead();
    assertThat(slack.actions()).hasSize(1);
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "yesterday", "2026-02-30", "10.02.2026"})
  void shouldShowAnExampleForAnythingButADate(String text) {
    // when
    var envelope = slack.command(CHANNEL, text);

    // then
    slack.awaitAction(
        noted(envelope, "Type a news day after the command, such as `/digest 2026-02-10`."));
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @ParameterizedTest
  @CsvSource({
    "2020-01-01, The news day 2020-01-01 was not captured.",
    "2026-02-03, There was no news in scope on 2026-02-03."
  })
  void shouldTellOnlyThePersonWhenThereIsNothingToPost(String day, String reason) {
    // when
    slack.command(CHANNEL, day);

    // then
    slack.awaitAction(told(reason));
    assertThat(slack.blocks()).isEmpty();
    assertThat(database.fetch("SELECT * FROM newsdesk.digest_message")).isEmpty();
  }

  @Test
  void shouldTellThePersonWhenTheDigestCannotBeBuilt() {
    // given
    anthropic.stubFailureFor(PRIMARY, 503);
    anthropic.stubFailureFor(FALLBACK, 503);

    // when
    slack.command(CHANNEL, DAY);

    // then
    slack.awaitAction(
        told("The digest of 2026-02-10 could not be built (AGL-NWS-0002). Ask again later."));
    assertThat(slack.blocks()).isEmpty();
  }

  @Test
  void shouldNotSendAgainWhenSlackMayHaveTakenTheMessage(CapturedOutput output) {
    // given
    stubDigest(SUMMARY);
    slack.loseAnswerOnce(POST_MESSAGE);

    // when
    slack.command(CHANNEL, DAY);

    // then
    var row = endedMessage();
    slack.awaitAction(
        told(
            "Slack did not say whether it took the message (AGL-NWS-0207). If the digest does not"
                + " appear in the channel, ask again."));
    assertThat(row.get("status", String.class)).isEqualTo("UNKNOWN");
    assertThat(slack.blocks()).hasSize(1);
    assertThat(output).contains("AGL-NWS-0207 The outcome of the digest message of run");
  }

  @Test
  void shouldNotSendAgainAfterAServerError(CapturedOutput output) {
    // given
    stubDigest(SUMMARY);
    slack.failOnce(POST_MESSAGE, 500);

    // when
    slack.command(CHANNEL, DAY);

    // then
    var row = endedMessage();
    assertThat(row.get("status", String.class)).isEqualTo("UNKNOWN");
    assertThat(slack.blocks()).isEmpty();
    assertThat(output).containsOnlyOnce("AGL-NWS-0207");
  }

  @Test
  void shouldSendAgainWhenSlackLimitsTheRate() {
    // given
    stubDigest(SUMMARY);
    slack.limitOnce(POST_MESSAGE, 0);

    // when
    slack.command(CHANNEL, DAY);

    // then
    var row = endedMessage();
    assertThat(row.intoMap()).containsAllEntriesOf(Map.of("status", "SENT", "attempts", 2));
    assertThat(slack.blocks()).hasSize(1);
  }

  @Test
  void shouldSayThatSlackRefusedTheMessage(CapturedOutput output) {
    // given
    stubDigest(SUMMARY);
    slack.refuseOnce(POST_MESSAGE, "not_in_channel");

    // when
    slack.command(CHANNEL, DAY);

    // then
    var row = endedMessage();
    slack.awaitAction(
        told(
            "The digest is ready, but Slack did not take the message (AGL-NWS-0206). Ask again"
                + " later."));
    assertThat(row.get("status", String.class)).isEqualTo("REFUSED");
    assertThat(output).contains("AGL-NWS-0206", "not_in_channel");
  }
}
