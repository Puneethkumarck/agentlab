package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.config.StartedNewsdesk.CHANNEL;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.SUMMARY;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.grouped;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.selected;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyWith;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.writtenAs;
import static com.agentlab.newsdesk.test.fixtures.DigestMessageFixtures.NEWS_OF_THE_TENTH;
import static com.agentlab.newsdesk.test.fixtures.DigestMessageFixtures.NO_NEWS_ON_THE_THIRD;
import static com.agentlab.newsdesk.test.fixtures.DigestMessageFixtures.TOO_MANY_GAPS_ON_THE_ELEVENTH;
import static com.agentlab.platform.slack.test.SlackAction.announced;
import static com.agentlab.platform.slack.test.StandInSlack.POST_MESSAGE;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.slack.test.SlackAction;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class DailyDigestBusinessTest extends ScheduledBusinessTest {

  private static final SlackAction TWELFTH =
      announced(CHANNEL, "No digest of 12 February 2026: too much of its news is missing.");
  private static final SlackAction THIRTEENTH =
      announced(CHANNEL, "No stablecoin news on 13 February 2026.");

  @Test
  void shouldSendNothingBeforeSevenAndTheDayOnceAfter() {
    // given
    setClock("2026-02-04T06:59:59Z");
    startWithSlack();
    awaitJobRuns(3);
    var early = slack.actions();

    // when
    clock.advance(Duration.ofSeconds(1));

    // then
    slack.awaitAction(NO_NEWS_ON_THE_THIRD);
    awaitJobRuns(5);
    assertThat(early).isEmpty();
    assertThat(slack.actions()).containsExactly(NO_NEWS_ON_THE_THIRD);
    assertThat(statuses()).containsExactly("SENT");
  }

  @Test
  void shouldSendTheDaysOfAPauseOldestFirst() {
    // given
    daysBack = 4;
    setClock("2026-02-14T12:00:00Z");
    anthropic.stubConversation(
        endTurn(selected(3)),
        endTurn(grouped(storyWith(3))),
        endTurn(writtenAs(SUMMARY)),
        endTurn(selected()));

    // when
    startWithSlack();

    // then
    slack.awaitAction(THIRTEENTH);
    awaitJobRuns(5);
    assertThat(slack.actions())
        .containsExactly(NEWS_OF_THE_TENTH, TOO_MANY_GAPS_ON_THE_ELEVENTH, TWELFTH, THIRTEENTH);
  }

  @Test
  void shouldNotSendADayAgainAfterARestart() {
    // given
    startWithSlack();
    slack.awaitAction(NO_NEWS_ON_THE_THIRD);
    awaitJobRuns(2);
    stop();

    // when
    startWithSlack();

    // then
    awaitJobRuns(5);
    assertThat(slack.actions()).containsExactly(NO_NEWS_ON_THE_THIRD);
  }

  @Test
  void shouldNotSendADayAgainAfterACrashWhileSending() {
    // given
    start();
    execute(
        """
        INSERT INTO newsdesk.digest_message
        VALUES (gen_random_uuid(), '2026-02-03', 'C0NEWS001', 'JOB', 'SENDING', 1,
                gen_random_uuid(), NULL, now(), now())
        """);
    stop();

    // when
    startWithSlack();

    // then
    awaitJobRuns(5);
    assertThat(slack.actions()).isEmpty();
    assertThat(statuses()).containsExactly("UNKNOWN");
    assertThat(
            meters()
                .get("agentlab.digest.messages")
                .tags("started_by", "JOB", "status", "UNKNOWN")
                .counter()
                .count())
        .isOne();
  }

  @Test
  void shouldSendADayOnceWithTwoInstances() {
    // given
    setClock("2026-02-04T06:00:00Z");
    startWithSlack();
    startWithSlack();

    // when
    clock.advance(Duration.ofHours(1));

    // then
    slack.awaitAction(NO_NEWS_ON_THE_THIRD);
    awaitJobRuns(10);
    assertThat(slack.actions()).containsExactly(NO_NEWS_ON_THE_THIRD);
  }

  @Test
  void shouldNotSendADaySomebodyAskedFor() {
    // given
    setClock("2026-02-04T06:00:00Z");
    startWithSlack();
    slack.awaitConnectionsOpened(1);
    slack.command(CHANNEL, "2026-02-03");
    slack.awaitAction(NO_NEWS_ON_THE_THIRD);

    // when
    clock.advance(Duration.ofHours(1));

    // then
    awaitJobRuns(5);
    assertThat(slack.actions()).filteredOn(NO_NEWS_ON_THE_THIRD::equals).hasSize(1);
  }

  @Test
  void shouldSendTheStoredDigestAgainAfterARefusal() {
    // given
    setClock("2026-02-11T12:00:00Z");
    slack.refuseOnce(POST_MESSAGE, "not_in_channel");
    anthropic.stubConversation(
        endTurn(selected(3)), endTurn(grouped(storyWith(3))), endTurn(writtenAs(SUMMARY)));

    // when
    startWithSlack();

    // then
    slack.awaitAction(NEWS_OF_THE_TENTH);
    awaitJobRuns(3);
    assertThat(slack.actions()).containsExactly(NEWS_OF_THE_TENTH);
    assertThat(statuses()).containsExactly("REFUSED", "SENT");
    assertThat(anthropic.messageRequests()).hasSize(3);
  }

  @Test
  void shouldDoNothingWithoutSlack() {
    // given
    daysBack = 4;
    setClock("2026-02-14T12:00:00Z");

    // when
    start();

    // then
    awaitJobRuns(5);
    assertThat(statuses()).isEmpty();
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldSendNoneOfTheFixtureDaysToday() {
    // given
    daysBack = 4;
    setClock("2026-12-23T12:00:00Z");

    // when
    startWithSlack();

    // then
    awaitJobRuns(5);
    assertThat(slack.actions()).isEmpty();
    assertThat(anthropic.messageRequests()).isEmpty();
  }
}
