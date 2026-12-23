package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.config.StartedNewsdesk.CHANNEL;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.SUMMARY;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.grouped;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.selected;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyWith;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.writtenAs;
import static com.agentlab.platform.slack.test.SlackAction.announced;
import static com.agentlab.platform.slack.test.SlackAction.noted;
import static com.agentlab.platform.slack.test.SlackAction.told;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.refusal;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.withUsage;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.time.Duration;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(
    properties = {
      "newsdesk.variants.chain.max-steps=3",
      "newsdesk.variants.chain.timeout=3s",
      "newsdesk.slack.requests-per-day=2"
    })
class DigestCommandEndingsBusinessTest extends SlackBusinessTest {

  private static final String DAY = "2026-02-10";
  private static final String NOT_CAPTURED =
      "The news of 2020-01-01 was not captured. Try another day.";
  private static final String USED_UP =
      "The news desk takes 2 requests a day, and today's are used up. Ask again after midnight"
          + " UTC.";

  DigestCommandEndingsBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  static Stream<Arguments> failingRuns() {
    var otherDay = "Asking again will probably end the same way, so try another day.";
    return Stream.of(
        arguments(
            List.of(endTurn(selected(99)), endTurn(selected(98))), "AGL-NWS-0001", "Ask again."),
        arguments(
            List.of(endTurn(selected(99)), endTurn(selected(3)), endTurn(grouped(storyWith(3)))),
            "AGL-NWS-0006",
            "Ask again."),
        arguments(
            List.of(withUsage(endTurn(selected(3)), 90_000, 1)), "AGL-NWS-0007", "Ask again."),
        arguments(
            List.of(
                endTurn(selected(3)),
                endTurn(grouped(storyWith(3))),
                endTurn(writtenAs("Write to press@corvid.example."))),
            "AGL-NWS-0010",
            otherDay),
        arguments(List.of(refusal()), "AGL-NWS-0011", otherDay));
  }

  @ParameterizedTest
  @MethodSource("failingRuns")
  void shouldTellThePersonHowTheRunEnded(List<String> replies, String code, String advice) {
    // given
    anthropic.stubConversation(replies.toArray(String[]::new));

    // when
    slack.command(CHANNEL, DAY);

    // then
    slack.awaitAction(
        told("The digest of 2026-02-10 could not be built (%s). %s".formatted(code, advice)));
    assertThat(slack.blocks()).isEmpty();
  }

  @Test
  void shouldSayThatATimedOutRunGoesOn() {
    // given
    anthropic.stubConversationFor(PRIMARY, endTurn(selected(3)));
    anthropic.delayEveryReply(Duration.ofMillis(3200));

    // when
    slack.command(CHANNEL, DAY);

    // then
    slack.awaitAction(
        told(
            "The digest of 2026-02-10 could not be built (AGL-NWS-0008). Ask again in a few"
                + " minutes; it goes on from where it stopped."));
    assertThat(slack.blocks()).isEmpty();
  }

  @Test
  void shouldSayThatTheModelIsUnavailable() {
    // given
    anthropic.stubFailureFor(PRIMARY, 503);
    anthropic.stubFailureFor(FALLBACK, 503);

    // when
    slack.command(CHANNEL, DAY);

    // then
    slack.awaitAction(
        told(
            "The digest of 2026-02-10 could not be built (AGL-NWS-0002). Ask again in a few"
                + " minutes; it goes on from where it stopped."));
    assertThat(slack.blocks()).isEmpty();
  }

  @Test
  void shouldSayThatTheSameDigestIsBeingBuilt() {
    // given
    outageAfterTheFirstStage();
    leaseUntil("1 hour");

    // when
    slack.command(CHANNEL, DAY);

    // then
    slack.awaitAction(
        told("The digest of 2026-02-10 is being built already. Ask again in a few minutes."));
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @ParameterizedTest
  @CsvSource({
    "2020-01-01, The news of 2020-01-01 was not captured. Try another day.",
    "2026-04-07, The news of 2026-04-07 is not complete yet. Ask again later.",
    "2026-03-31, Too much of the news of 2026-03-31 is missing for a digest. Try another day."
  })
  void shouldTellRefusedDaysApart(String day, String reply) {
    // when
    slack.command(CHANNEL, day);

    // then
    slack.awaitAction(told(reply));
    assertThat(slack.blocks()).isEmpty();
    assertThat(database.fetch("SELECT * FROM newsdesk.digest_message")).isEmpty();
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldPostOneLineForEveryoneWhenADayHadNoNews() {
    // when
    slack.command(CHANNEL, "2026-02-03");

    // then
    slack.awaitAction(announced(CHANNEL, "No stablecoin news on 3 February 2026."));
    var row = endedMessage();
    assertThat(row.get("status", String.class)).isEqualTo("SENT");
    assertThat(slack.actions()).hasSize(2);
  }

  @Test
  void shouldNameTheFeedsWithAGap() {
    // given
    stubDigest(SUMMARY);

    // when
    slack.command(CHANNEL, "2026-03-10");

    // then
    endedMessage();
    assertThat(slack.blocks())
        .singleElement()
        .asString()
        .contains("Some news of this day may be missing. Feeds with a gap: authority, tollgate");
  }

  @Test
  void shouldTakeTheNewestDayThatCanBeAskedFor() {
    // given
    stubDigest(SUMMARY);

    // when
    var envelope = slack.command(CHANNEL, "");

    // then
    slack.awaitAction(noted(envelope, "Getting the newest digest. A new one takes a few minutes."));
    slack.awaitAction(announced(CHANNEL, "Stablecoin news of 10 February 2026"));
  }

  @Test
  void shouldSayThatNoDayCanBeAskedForYet() {
    // given
    clock.advance(Duration.ofDays(365));

    // when
    slack.command(CHANNEL, "");

    // then
    slack.awaitAction(
        told(
            "None of the last 4 news days can be asked for yet. Ask again later, or add an earlier"
                + " day, such as `/digest 2026-02-10`."));
    assertThat(slack.blocks()).isEmpty();
  }

  @Test
  void shouldRefuseTheRequestPastTheLimitAlsoWhenTheOthersPostedNothing() {
    // given
    slack.command("C0OTHER01", DAY);
    slack.command(CHANNEL, "yesterday");
    slack.command(CHANNEL, "2020-01-01");
    slack.command(CHANNEL, "2020-01-01");
    slack.awaitActions(told(NOT_CAPTURED), 2);

    // when
    slack.command(CHANNEL, DAY);

    // then
    slack.awaitAction(told(USED_UP));
    assertThat(slack.blocks()).isEmpty();
    assertThat(anthropic.messageRequests()).isEmpty();
    assertThat(database.fetch("SELECT * FROM newsdesk.digest_message")).isEmpty();
  }

  @Test
  void shouldTakeCommandsAgainOnTheNextDay() {
    // given
    slack.command(CHANNEL, "2020-01-01");
    slack.command(CHANNEL, "2020-01-01");
    slack.awaitActions(told(NOT_CAPTURED), 2);
    clock.advance(Duration.ofHours(12));

    // when
    slack.command(CHANNEL, "2026-02-03");

    // then
    slack.awaitAction(announced(CHANNEL, "No stablecoin news on 3 February 2026."));
  }
}
