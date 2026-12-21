package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.NOTHING_IN_SCOPE;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.SUMMARY;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.reply;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storiesCiting;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyOf;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.ORDINARY_DAY;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.api.model.DigestResponse;
import com.agentlab.newsdesk.api.model.DigestRunResponse;
import com.agentlab.platform.run.RunOutcome;

import java.time.OffsetDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;

class StoredDigestBusinessTest extends BusinessTest {

  private static final String REQUEST = "{\"date\":\"2026-02-10\",\"variant\":\"baseline\"}";
  private static final String FRESH =
      "{\"date\":\"2026-02-10\",\"variant\":\"baseline\",\"fresh\":true}";
  private static final String FIRST_ITEM = endTurn(reply(0, storiesCiting(1, 1)));
  private static final String SECOND_ITEM = endTurn(reply(0, storiesCiting(2, 2)));

  StoredDigestBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldReturnTheStoredDigestWithoutAModelCall() {
    // given
    anthropic.stubConversation(FIRST_ITEM);
    var first = send(REQUEST).run();

    // when
    var again = send(REQUEST).run();

    // then
    var builtAt =
        database
            .fetchSingle("SELECT built_at FROM newsdesk.stored_digest")
            .get("built_at", OffsetDateTime.class)
            .toInstant();
    assertThat(first.stored()).isFalse();
    assertThat(again)
        .isEqualTo(
            new DigestRunResponse(
                RunOutcome.ANSWERED,
                null,
                first.runId(),
                null,
                true,
                builtAt,
                null,
                List.of(),
                new DigestResponse(List.of(storyOf(ORDINARY_DAY, SUMMARY, 1)), 0, true)));
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @ParameterizedTest
  @ValueSource(strings = {"2026-02-03", "2026-02-13"})
  void shouldReturnAStoredNotFound(String date) {
    // given
    anthropic.stubConversation(endTurn(NOTHING_IN_SCOPE));
    var first = baselineOf(date);
    resetModel();

    // when
    var again = baselineOf(date);

    // then
    assertThat(first.outcome()).isEqualTo(RunOutcome.NOT_FOUND);
    assertThat(again)
        .isEqualTo(
            new DigestRunResponse(
                first.outcome(),
                first.errorCode(),
                first.runId(),
                null,
                true,
                database
                    .fetchSingle("SELECT built_at FROM newsdesk.stored_digest")
                    .get("built_at", OffsetDateTime.class)
                    .toInstant(),
                null,
                first.feedsWithGap(),
                first.digest()));
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldStillListTheFeedsWithAGapOfAPartialDay() {
    // given
    anthropic.stubConversation(FIRST_ITEM);
    var first = baselineOf("2026-03-10");

    // when
    var again = baselineOf("2026-03-10");

    // then
    assertThat(first.feedsWithGap()).containsExactly("authority", "tollgate");
    assertThat(again)
        .isEqualTo(
            new DigestRunResponse(
                first.outcome(),
                first.errorCode(),
                first.runId(),
                null,
                true,
                database
                    .fetchSingle("SELECT built_at FROM newsdesk.stored_digest")
                    .get("built_at", OffsetDateTime.class)
                    .toInstant(),
                null,
                first.feedsWithGap(),
                first.digest()));
  }

  @Test
  void shouldRunAgainAfterAnAnswerOfTheFallbackModel() {
    // given
    anthropic.stubFailureFor(PRIMARY, 529);
    anthropic.stubConversationFor(FALLBACK, FIRST_ITEM);
    var byTheFallback = send(REQUEST).run();
    resetModel();
    anthropic.stubConversation(SECOND_ITEM);

    // when
    var again = send(REQUEST).run();

    // then
    assertThat(byTheFallback.outcome()).isEqualTo(RunOutcome.ANSWERED);
    assertThat(again)
        .isEqualTo(
            new DigestRunResponse(
                RunOutcome.ANSWERED,
                null,
                again.runId(),
                null,
                false,
                null,
                null,
                List.of(),
                new DigestResponse(List.of(storyOf(ORDINARY_DAY, SUMMARY, 2)), 0, true)));
    assertThat(again.runId()).isNotEqualTo(byTheFallback.runId());
    assertThat(anthropic.messageRequestsFor(PRIMARY)).hasSize(1);
  }

  @Test
  void shouldReturnTheDigestAFreshRequestBuiltLast() {
    // given
    anthropic.stubConversation(FIRST_ITEM, SECOND_ITEM);
    send(REQUEST);
    var fresh = send(FRESH).run();

    // when
    var again = send(REQUEST).run();

    // then
    assertThat(fresh.stored()).isFalse();
    assertThat(again)
        .isEqualTo(
            new DigestRunResponse(
                fresh.outcome(),
                fresh.errorCode(),
                fresh.runId(),
                null,
                true,
                database
                    .fetchSingle("SELECT built_at FROM newsdesk.stored_digest")
                    .get("built_at", OffsetDateTime.class)
                    .toInstant(),
                null,
                fresh.feedsWithGap(),
                fresh.digest()));
  }

  @Test
  void shouldKeepTheEarlierDigestWhenAFreshRequestFails() {
    // given
    anthropic.stubConversation(FIRST_ITEM, endTurn("{}"), endTurn("{}"));
    var first = send(REQUEST).run();
    var fresh = send(FRESH).run();

    // when
    var again = send(REQUEST).run();

    // then
    assertThat(fresh.outcome()).isEqualTo(RunOutcome.INVALID_ANSWER);
    assertThat(again)
        .isEqualTo(
            new DigestRunResponse(
                first.outcome(),
                first.errorCode(),
                first.runId(),
                null,
                true,
                database
                    .fetchSingle("SELECT built_at FROM newsdesk.stored_digest")
                    .get("built_at", OffsetDateTime.class)
                    .toInstant(),
                null,
                first.feedsWithGap(),
                first.digest()));
  }

  @Test
  void shouldReturnTheStoredDigestWhileAFreshRunHoldsTheRequest() {
    // given
    anthropic.stubConversation(endTurn(reply(0, storiesCiting(1, 1))));
    var first = send(REQUEST).run();
    resetModel();
    anthropic.stubFailure(503);
    send(FRESH);
    leaseUntil("1 hour");

    // when
    var held = List.of(send(REQUEST), send(FRESH));

    // then
    var again = held.getFirst().run();
    assertThat(again)
        .isEqualTo(
            new DigestRunResponse(
                first.outcome(),
                first.errorCode(),
                first.runId(),
                null,
                true,
                database
                    .fetchSingle("SELECT built_at FROM newsdesk.stored_digest")
                    .get("built_at", OffsetDateTime.class)
                    .toInstant(),
                null,
                first.feedsWithGap(),
                first.digest()));
    assertThat(held.getLast().error().code()).isEqualTo("AGL-NWS-0204");
  }
}
