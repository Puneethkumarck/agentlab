package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.NOTHING_IN_SCOPE;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.reply;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storiesCiting;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storiesOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.story;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyOf;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.BUSY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.ORDINARY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.PARTIAL_DAY;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.api.model.DigestResponse;
import com.agentlab.newsdesk.api.model.DigestRunResponse;
import com.agentlab.platform.run.RunOutcome;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

class DigestBusinessTest extends BusinessTest {

  DigestBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldAnswerWithTheStoriesInTheReplysOrder() {
    // given
    anthropic.stubConversation(
        endTurn(reply(0, story("Corvid gets a licence.", 3), story("Wallets open again.", 1, 2))));

    // when
    var response = baselineOf("2026-02-10");

    // then
    assertThat(response)
        .isEqualTo(
            new DigestRunResponse(
                RunOutcome.ANSWERED,
                null,
                response.runId(),
                null,
                false,
                null,
                null,
                List.of(),
                new DigestResponse(
                    List.of(
                        storyOf(ORDINARY_DAY, "Corvid gets a licence.", 3),
                        storyOf(ORDINARY_DAY, "Wallets open again.", 1, 2)),
                    0,
                    true)));
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @Test
  void shouldSayHowManyStoriesOfABusyDayAreNotShown() {
    // given
    anthropic.stubConversation(endTurn(reply(2, storiesCiting(1, 10))));

    // when
    var response = baselineOf("2026-02-20");

    // then
    assertThat(response.digest())
        .isEqualTo(new DigestResponse(storiesOf(BUSY_DAY, 1, 10), 2, true));
  }

  @Test
  void shouldListTheFeedsWithAGapWithoutTellingTheModel() {
    // given
    anthropic.stubConversation(endTurn(reply(0, storiesCiting(2, 2))));

    // when
    var response = baselineOf("2026-03-10");

    // then
    assertThat(response)
        .isEqualTo(
            new DigestRunResponse(
                RunOutcome.ANSWERED,
                null,
                response.runId(),
                null,
                false,
                null,
                null,
                List.of("authority", "tollgate"),
                new DigestResponse(storiesOf(PARTIAL_DAY, 2, 2), 0, true)));
    assertThat(systemPrompt(0) + userMessage(0)).doesNotContainIgnoringCase("gap", "authority");
  }

  @Test
  void shouldNotCallTheModelForADayWithoutItems() {
    // when
    var response = baselineOf("2026-02-03");

    // then
    assertThat(response)
        .isEqualTo(
            new DigestRunResponse(
                RunOutcome.NOT_FOUND,
                "AGL-NWS-0005",
                response.runId(),
                null,
                false,
                null,
                null,
                List.of(),
                null));
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldFindNothingOnAQuietDay() {
    // given
    anthropic.stubConversation(endTurn(NOTHING_IN_SCOPE));

    // when
    var response = baselineOf("2026-02-13");

    // then
    assertThat(response)
        .isEqualTo(
            new DigestRunResponse(
                RunOutcome.NOT_FOUND,
                "AGL-NWS-0005",
                response.runId(),
                null,
                false,
                null,
                null,
                List.of(),
                null));
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @Test
  void shouldRepairADigestThatCitesAnUnknownItem() {
    // given
    anthropic.stubConversation(
        endTurn(reply(0, storiesCiting(99, 99))), endTurn(reply(0, storiesCiting(3, 3))));

    // when
    var response = baselineOf("2026-02-10");

    // then
    assertThat(response.digest())
        .isEqualTo(new DigestResponse(storiesOf(ORDINARY_DAY, 3, 3), 0, true));
    assertThat(anthropic.messageRequests()).hasSize(2);
    assertThat(anthropic.messageRequests().getLast().get("messages").toString())
        .contains("story 1 cites item 99, which is not an item of the day");
  }

  @Test
  void shouldNameTheStageWhoseReplyStaysInvalid() {
    // given
    anthropic.stubConversation(
        endTurn(reply(0, storiesCiting(99, 99))), endTurn(reply(0, storiesCiting(99, 99))));

    // when
    var response = baselineOf("2026-02-10");

    // then
    assertThat(response)
        .isEqualTo(
            new DigestRunResponse(
                RunOutcome.INVALID_ANSWER,
                "AGL-NWS-0001",
                response.runId(),
                null,
                false,
                null,
                "digest",
                null,
                null));
    assertThat(anthropic.messageRequests()).hasSize(2);
  }
}
