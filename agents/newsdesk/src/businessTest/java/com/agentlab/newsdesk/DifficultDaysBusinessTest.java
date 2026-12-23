package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.BusinessTest.FALLBACK;
import static com.agentlab.newsdesk.BusinessTest.PRIMARY;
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
import static com.agentlab.platform.test.wiremock.AnthropicStubs.refusal;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.test.fixtures.CorpusCopy;
import com.agentlab.platform.slack.test.SlackAction;

import java.io.IOException;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DifficultDaysBusinessTest extends ScheduledBusinessTest {

  private static final String LAST_CAPTURE_OF_THE_THIRD = "2026-02-04T0600";
  private static final SlackAction TENTH_GIVEN_UP =
      announced(
          CHANNEL,
          "No digest of 10 February 2026: the news desk gave up after several attempts. Type"
              + " /digest 2026-02-10 to ask for it.");
  private static final String[] DIGEST = {
    endTurn(selected(3)), endTurn(grouped(storyWith(3))), endTurn(writtenAs(SUMMARY))
  };

  @TempDir private Path folder;

  @Test
  void shouldSendADayOnceItIsReady() throws IOException {
    // given
    var corpus = CorpusCopy.in(folder);
    corpus.takeAwayFrom(LAST_CAPTURE_OF_THE_THIRD);
    startWithSlack(corpus.setting());
    awaitJobRuns(7);
    var early = slack.actions();

    // when
    corpus.putBack(LAST_CAPTURE_OF_THE_THIRD);

    // then
    slack.awaitAction(NO_NEWS_ON_THE_THIRD);
    assertThat(early).isEmpty();
    assertThat(slack.actions()).containsExactly(NO_NEWS_ON_THE_THIRD);
  }

  @Test
  void shouldNotCountACorpusThatCannotBeRead() throws IOException {
    // given
    var corpus = CorpusCopy.in(folder);
    corpus.emptyManifestOf(LAST_CAPTURE_OF_THE_THIRD);
    startWithSlack(corpus.setting());
    awaitJobRuns(7);
    var early = slack.actions();

    // when
    corpus.restoreManifestOf(LAST_CAPTURE_OF_THE_THIRD);

    // then
    slack.awaitAction(NO_NEWS_ON_THE_THIRD);
    assertThat(early).isEmpty();
    assertThat(slack.actions()).containsExactly(NO_NEWS_ON_THE_THIRD);
  }

  @Test
  void shouldNameTheFeedsWithAGap() {
    // given
    setClock("2026-03-11T12:00:00Z");
    anthropic.stubConversation(DIGEST);

    // when
    startWithSlack();

    // then
    slack.awaitAction(announced(CHANNEL, "Stablecoin news of 10 March 2026"));
    assertThat(slack.blocks())
        .singleElement()
        .asString()
        .contains("Some news of this day may be missing. Feeds with a gap: authority, tollgate");
  }

  @Test
  void shouldSayOnceThatADayHasTooManyGaps() {
    // given
    setClock("2026-02-12T12:00:00Z");

    // when
    startWithSlack();

    // then
    slack.awaitAction(TOO_MANY_GAPS_ON_THE_ELEVENTH);
    awaitJobRuns(5);
    assertThat(slack.actions()).containsExactly(TOO_MANY_GAPS_ON_THE_ELEVENTH);
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldNotAdviseToAskForADayWithTooManyGaps() {
    // given
    setClock("2026-02-12T12:00:00Z");
    slack.refuseTimes(POST_MESSAGE, "not_in_channel", 5);

    // when
    startWithSlack();

    // then
    slack.awaitAction(TOO_MANY_GAPS_ON_THE_ELEVENTH);
    awaitJobRuns(5);
    assertThat(slack.actions()).containsExactly(TOO_MANY_GAPS_ON_THE_ELEVENTH);
  }

  @Test
  void shouldGiveUpADayThatKeepsFailingAndGoOnWithTheNext() {
    // given
    daysBack = 2;
    setClock("2026-02-12T12:00:00Z");
    anthropic.stubConversation(Stream.generate(() -> refusal()).limit(5).toArray(String[]::new));

    // when
    startWithSlack();

    // then
    slack.awaitAction(TOO_MANY_GAPS_ON_THE_ELEVENTH);
    awaitJobRuns(5);
    assertThat(slack.actions()).containsExactly(TENTH_GIVEN_UP, TOO_MANY_GAPS_ON_THE_ELEVENTH);
    assertThat(anthropic.messageRequests()).hasSize(5);
  }

  @Test
  void shouldStillPostADayThatWasGivenUpWhenSomebodyAsks() {
    // given
    setClock("2026-02-11T12:00:00Z");
    anthropic.stubConversation(
        Stream.concat(Stream.generate(() -> refusal()).limit(5), Stream.of(DIGEST))
            .toArray(String[]::new));
    startWithSlack();
    slack.awaitConnectionsOpened(1);
    slack.awaitAction(TENTH_GIVEN_UP);

    // when
    slack.command(CHANNEL, "2026-02-10");

    // then
    slack.awaitAction(NEWS_OF_THE_TENTH);
    assertThat(anthropic.messageRequests()).hasSize(8);
  }

  @Test
  void shouldStaySilentWhenSlackRefusesTheLineToo() {
    // given
    daysBack = 2;
    setClock("2026-02-12T12:00:00Z");
    slack.refuseTimes(POST_MESSAGE, "not_in_channel", 6);
    anthropic.stubConversation(DIGEST);

    // when
    startWithSlack();

    // then
    slack.awaitAction(TOO_MANY_GAPS_ON_THE_ELEVENTH);
    awaitJobRuns(5);
    assertThat(slack.actions()).containsExactly(TOO_MANY_GAPS_ON_THE_ELEVENTH);
    assertThat(statuses())
        .containsExactly("REFUSED", "REFUSED", "REFUSED", "REFUSED", "REFUSED", "REFUSED", "SENT");
    assertThat(anthropic.messageRequests()).hasSize(3);
  }

  @Test
  void shouldBuildADigestOfTheFallbackModelAgainAfterARefusal() {
    // given
    setClock("2026-02-11T12:00:00Z");
    slack.refuseOnce(POST_MESSAGE, "not_in_channel");
    anthropic.stubFailureFor(PRIMARY, 503);
    anthropic.stubConversationFor(
        FALLBACK, Stream.of(DIGEST, DIGEST).flatMap(Stream::of).toArray(String[]::new));

    // when
    startWithSlack();

    // then
    slack.awaitAction(NEWS_OF_THE_TENTH);
    assertThat(statuses()).containsExactly("REFUSED", "SENT");
    assertThat(anthropic.messageRequestsFor(FALLBACK)).hasSize(6);
  }
}
