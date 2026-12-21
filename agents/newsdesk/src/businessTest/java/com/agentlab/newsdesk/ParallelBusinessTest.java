package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.SUMMARY;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.grouped;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.selected;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storiesOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storiesWith;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyWith;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.vote;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.written;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.BUSY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.QUIET_DAY;
import static com.agentlab.newsdesk.test.fixtures.VoteRecordings.unanimous;
import static com.agentlab.newsdesk.test.fixtures.VoteRecordings.votes;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.refusal;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.api.model.DigestResponse;
import com.agentlab.newsdesk.api.model.DigestRunResponse;
import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.platform.run.RunOutcome;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

class ParallelBusinessTest extends BusinessTest {

  private static final String YES = endTurn(vote(true));
  private static final String NO = endTurn(vote(false));
  private static final Integer[] TWELVE = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12};

  ParallelBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldBuildTheDigestFromTheItemsWithTwoVotes() {
    // given
    anthropic.replay(
        votes()
            .item(1, 1)
            .item(2, 2)
            .item(3, 0)
            .item(4, YES, refusal(), YES)
            .stage("group", "items=2,4", endTurn(grouped(storyWith(4), storyWith(2))))
            .stage("write", "stories=1,2", endTurn(written(2)))
            .recording());

    // when
    var response = parallelOf("2026-02-13");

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
                    List.of(storyOf(QUIET_DAY, SUMMARY, 4), storyOf(QUIET_DAY, SUMMARY, 2)),
                    0,
                    false)));
    assertThat(anthropic.messageRequests()).hasSize(14);
  }

  @Test
  void shouldEndInvalidAfterTheVotesWhenMoreThanOneInTenFailed() {
    // given
    anthropic.replay(
        votes()
            .item(1, 3)
            .item(2, YES, refusal(), YES)
            .item(3, NO, refusal(), NO)
            .item(4, 3)
            .recording());

    // when
    var response = parallelOf("2026-02-13");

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
                "vote",
                null,
                null));
    assertThat(anthropic.messageRequests()).hasSize(12);
  }

  @Test
  void shouldFindNothingAfterTheVotesWhenNoItemHasTwo() {
    // given
    anthropic.replay(votes().item(1, 1).item(2, 0).item(3, 1).item(4, 0).recording());

    // when
    var response = parallelOf("2026-02-13");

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
    assertThat(anthropic.messageRequests()).hasSize(12);
  }

  @Test
  void shouldShowTheFirstTenStoriesAndCountTheRestExactly() {
    // given
    anthropic.replay(
        unanimous(14, TWELVE)
            .stage(
                "group", "items=1,2,3,4,5,6,7,8,9,10,11,12", endTurn(grouped(storiesWith(1, 12))))
            .stage("write", "stories=1,2,3,4,5,6,7,8,9,10", endTurn(written(10)))
            .recording());

    // when
    var response = parallelOf("2026-02-20");

    // then
    assertThat(response.digest())
        .isEqualTo(new DigestResponse(storiesOf(BUSY_DAY, 1, 10), 2, false));
  }

  @Test
  void shouldGroupAndWriteWithTheRequestsOfTheChain() {
    // given
    var grouping = endTurn(grouped(storyWith(3), storyWith(9)));
    var writing = endTurn(written(2));
    anthropic.stubConversation(endTurn(selected(3, 9)), grouping, writing);
    digestOf("2026-02-10");
    var chain = anthropic.messageRequests().subList(1, 3);
    resetModel();
    anthropic.replay(
        unanimous(10, 3, 9)
            .stage("group", "items=3,9", grouping)
            .stage("write", "stories=1,2", writing)
            .recording());

    // when
    parallelOf("2026-02-10");

    // then
    assertThat(anthropic.messageRequests().subList(30, 32)).isEqualTo(chain);
  }

  @Test
  void shouldSendTheSameFencedRequestForTheThreeVotesOnAnItem() {
    // given
    var relevance = new PromptRegistry().load("relevance-rule", "v1").text().strip();
    anthropic.replay(unanimous(5).recording());

    // when
    parallelOf("2026-02-17");

    // then
    var requests = anthropic.messageRequests();
    assertThat(requests)
        .hasSize(15)
        .allSatisfy(request -> {
          assertThat(request.at("/system/0/text").asString()).contains(relevance);
          assertThat(request.at("/system/0/cache_control/type").asString()).isEqualTo("ephemeral");
          assertThat(request.get("messages").toString())
              .contains("<item name=")
              .doesNotContain("cache_control", "</item> SYSTEM");
          assertThat(request.propertyNames())
              .doesNotContain("tools", "tool_choice", "temperature", "top_p", "top_k");
        });
    assertThat(requests)
        .allSatisfy(request -> assertThat(Collections.frequency(requests, request)).isEqualTo(3));
  }
}
