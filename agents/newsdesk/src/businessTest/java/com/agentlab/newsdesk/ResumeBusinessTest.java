package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.SUMMARY;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.grouped;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.selected;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storiesOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storiesWith;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyWith;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.written;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.writtenStory;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.ORDINARY_DAY;
import static com.agentlab.newsdesk.test.fixtures.VoteRecordings.unanimous;
import static com.agentlab.newsdesk.test.fixtures.VoteRecordings.votes;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.api.model.DigestResponse;
import com.agentlab.newsdesk.api.model.DigestRunResponse;
import com.agentlab.newsdesk.domain.digest.Category;
import com.agentlab.platform.run.RunOutcome;

import java.time.Duration;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(
    properties = {
      "newsdesk.variants.chain.timeout=3500ms",
      "newsdesk.variants.route.timeout=5500ms",
      "newsdesk.variants.parallel.timeout=3500ms",
      "newsdesk.variants.orchestrator-workers.timeout=1900ms"
    })
class ResumeBusinessTest extends BusinessTest {

  private static final String REQUEST = "{\"date\":\"2026-02-10\"}";
  private static final String FRESH = "{\"date\":\"2026-02-10\",\"fresh\":true}";
  private static final String SELECTION = endTurn(selected(3));
  private static final String GROUPING = endTurn(grouped(storyWith(3)));
  private static final String WRITING = endTurn(written(1));

  private static final DigestResponse DIGEST =
      new DigestResponse(List.of(storyOf(ORDINARY_DAY, SUMMARY, 3)), 0, false);

  private static final String ROUTE = "{\"date\":\"2026-02-10\",\"variant\":\"route\"}";
  private static final String PARALLEL = "{\"date\":\"2026-02-10\",\"variant\":\"parallel\"}";
  private static final String ORCHESTRATOR =
      "{\"date\":\"2026-02-10\",\"variant\":\"orchestrator-workers\"}";
  private static final String ALL_ITEMS = "items=1,2,3,4,5,6,7,8,9,10";
  private static final String THREE_ITEMS = endTurn(selected(2, 3, 9));
  private static final String THREE_STORIES =
      endTurn(
          grouped(
              storyOf(Category.BUSINESS, 3),
              storyOf(Category.REGULATION, 2),
              storyOf(Category.TECHNOLOGY, 9)));
  private static final String STORY = endTurn(writtenStory());
  private static final DigestResponse ROUTED =
      new DigestResponse(
          List.of(
              storyOf(ORDINARY_DAY, Category.BUSINESS, 3),
              storyOf(ORDINARY_DAY, Category.REGULATION, 2),
              storyOf(ORDINARY_DAY, Category.TECHNOLOGY, 9)),
          0,
          false);

  ResumeBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldAskOnlyForTheLastStageAfterATimeout() {
    // given
    anthropic.stubSlowConversation(Duration.ofSeconds(2), SELECTION, GROUPING);
    var timedOut = send(REQUEST).run();
    resetModel();
    anthropic.stubConversation(WRITING);

    // when
    var resumed = send(REQUEST).run();

    // then
    assertThat(timedOut.outcome()).isEqualTo(RunOutcome.TIMEOUT);
    assertThat(resumed)
        .isEqualTo(
            new DigestRunResponse(
                RunOutcome.ANSWERED,
                null,
                resumed.runId(),
                timedOut.runId(),
                false,
                null,
                null,
                List.of(),
                DIGEST));
    assertThat(anthropic.messageHeaders("X-Stage")).containsExactly("write");
  }

  @Test
  void shouldNotAskForTheFirstStageAgainAfterAnOutage() {
    // given
    var stopped = outageAfterTheFirstStage();
    anthropic.stubConversation(GROUPING, WRITING);

    // when
    var resumed = send(REQUEST).run();

    // then
    assertThat(resumed)
        .isEqualTo(
            new DigestRunResponse(
                RunOutcome.ANSWERED,
                null,
                resumed.runId(),
                stopped,
                false,
                null,
                null,
                List.of(),
                DIGEST));
    assertThat(anthropic.messageHeaders("X-Stage")).containsExactly("group", "write");
  }

  @Test
  void shouldResumeACrashedRunOnceItsLeaseIsOver() {
    // given
    var crashed = outageAfterTheFirstStage();
    leaseUntil("1 hour");
    var whileHeld = send(REQUEST);
    leaseUntil("-1 second");
    anthropic.stubConversation(GROUPING, WRITING);

    // when
    var resumed = send(REQUEST).run();

    // then
    assertThat(whileHeld.status()).isEqualTo(409);
    assertThat(resumed.resumedFrom()).isEqualTo(crashed);
  }

  @ParameterizedTest
  @ValueSource(strings = {REQUEST, FRESH})
  void shouldRefuseTheSameRequestWhileARunHoldsIt(String request) {
    // given
    outageAfterTheFirstStage();
    leaseUntil("1 hour");

    // when
    var reply = send(request);

    // then
    assertThat(reply.status()).isEqualTo(409);
    assertThat(reply.error().code()).isEqualTo("AGL-NWS-0204");
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldRunWholeWhenFresh() {
    // given
    outageAfterTheFirstStage();
    anthropic.stubConversation(SELECTION, GROUPING, WRITING);

    // when
    var fresh = send(FRESH).run();

    // then
    assertThat(fresh)
        .isEqualTo(
            new DigestRunResponse(
                RunOutcome.ANSWERED,
                null,
                fresh.runId(),
                null,
                false,
                null,
                null,
                List.of(),
                DIGEST));
    assertThat(anthropic.messageRequests()).hasSize(3);
  }

  @Test
  void shouldAskOnlyForTheStoriesNotWrittenAfterATimeout() {
    // given
    anthropic.stubSlowConversation(Duration.ofSeconds(2), THREE_ITEMS, THREE_STORIES, STORY);
    var timedOut = send(ROUTE).run();
    resetModel();
    anthropic.stubConversation(STORY, STORY);

    // when
    var resumed = send(ROUTE).run();

    // then
    assertThat(timedOut.outcome()).isEqualTo(RunOutcome.TIMEOUT);
    assertThat(resumed)
        .isEqualTo(
            new DigestRunResponse(
                RunOutcome.ANSWERED,
                null,
                resumed.runId(),
                timedOut.runId(),
                false,
                null,
                null,
                List.of(),
                ROUTED));
    assertThat(anthropic.messageHeaders("X-Stage"))
        .containsExactly("write-regulation", "write-technology");
    assertThat(anthropic.messageHeaders("X-Stage-Input")).containsExactly("stories=2", "stories=3");
  }

  @Test
  void shouldAskEveryVoteOnceOverTwoRunsWhenTheFirstTimesOut() {
    // given
    anthropic.replay(
        unanimous(10, 3)
            .stage("group", "items=3", GROUPING)
            .stage("write", "stories=1", WRITING)
            .recording());
    anthropic.delayEveryReply(Duration.ofSeconds(1));
    var timedOut = send(PARALLEL).run();
    anthropic.delayEveryReply(Duration.ZERO);

    // when
    var resumed = send(PARALLEL).run();

    // then
    assertThat(timedOut.outcome()).isEqualTo(RunOutcome.TIMEOUT);
    assertThat(resumed)
        .isEqualTo(
            new DigestRunResponse(
                RunOutcome.ANSWERED,
                null,
                resumed.runId(),
                timedOut.runId(),
                false,
                null,
                null,
                List.of(),
                DIGEST));
    assertThat(anthropic.messageHeaders("X-Stage"))
        .hasSize(32)
        .filteredOn("vote"::equals)
        .hasSize(30);
  }

  @Test
  void shouldAskOnlyForTheMissingVotesAfterAnOutage() {
    // given
    var votes =
        unanimous(10, 3)
            .stage("group", "items=3", GROUPING)
            .stage("write", "stories=1", WRITING)
            .recording();
    anthropic.replay(votes);
    anthropic.stubFailureForInput("items=10", 503);
    var stopped = endedByAnOutage(PARALLEL);
    anthropic.replay(votes);

    // when
    var resumed = send(PARALLEL).run();

    // then
    assertThat(resumed)
        .isEqualTo(
            new DigestRunResponse(
                RunOutcome.ANSWERED,
                null,
                resumed.runId(),
                stopped,
                false,
                null,
                null,
                List.of(),
                DIGEST));
    assertThat(anthropic.messageHeaders("X-Stage-Input"))
        .containsExactly("items=10", "items=10", "items=10", "items=3", "stories=1");
  }

  @Test
  void shouldAskOnlyForTheStoriesNotWrittenAfterAnOutage() {
    // given
    var stopped = outageAfter(ROUTE, THREE_ITEMS, THREE_STORIES, STORY);
    anthropic.stubConversation(STORY, STORY);

    // when
    var resumed = send(ROUTE).run();

    // then
    assertThat(resumed)
        .isEqualTo(
            new DigestRunResponse(
                RunOutcome.ANSWERED,
                null,
                resumed.runId(),
                stopped,
                false,
                null,
                null,
                List.of(),
                ROUTED));
    assertThat(anthropic.messageHeaders("X-Stage"))
        .containsExactly("write-regulation", "write-technology");
    assertThat(anthropic.messageHeaders("X-Stage-Input")).containsExactly("stories=2", "stories=3");
  }

  @Test
  void shouldAskOnlyTheWorkersNotStartedBeforeATimeout() {
    // given
    var recording = votes().stage("plan", ALL_ITEMS, endTurn(grouped(storiesWith(1, 7))));
    IntStream.rangeClosed(1, 7)
        .forEach(story -> recording.stage("write-story", "stories=" + story, STORY));
    anthropic.replay(recording.recording());
    anthropic.delayEveryReply(Duration.ofSeconds(1));
    var timedOut = send(ORCHESTRATOR).run();
    anthropic.delayEveryReply(Duration.ZERO);

    // when
    var resumed = send(ORCHESTRATOR).run();

    // then
    assertThat(timedOut.outcome()).isEqualTo(RunOutcome.TIMEOUT);
    assertThat(resumed)
        .isEqualTo(
            new DigestRunResponse(
                RunOutcome.ANSWERED,
                null,
                resumed.runId(),
                timedOut.runId(),
                false,
                null,
                null,
                List.of(),
                new DigestResponse(storiesOf(ORDINARY_DAY, 1, 7), 0, false)));
    var asked = anthropic.messageHeaders("X-Stage-Input");
    assertThat(asked).hasSize(8).doesNotHaveDuplicates();
    assertThat(asked.subList(6, 8)).containsExactlyInAnyOrder("stories=6", "stories=7");
  }

  @Test
  void shouldAskOnlyTheFailedWorkerAfterAnOutage() {
    // given
    var recording =
        votes()
            .stage("plan", ALL_ITEMS, THREE_STORIES)
            .stage("write-story", "stories=1", STORY)
            .stage("write-story", "stories=2", STORY)
            .stage("write-story", "stories=3", STORY)
            .recording();
    anthropic.replay(recording);
    anthropic.stubFailureForInput("stories=2", 503);
    var stopped = endedByAnOutage(ORCHESTRATOR);
    anthropic.replay(recording);

    // when
    var resumed = send(ORCHESTRATOR).run();

    // then
    assertThat(resumed)
        .isEqualTo(
            new DigestRunResponse(
                RunOutcome.ANSWERED,
                null,
                resumed.runId(),
                stopped,
                false,
                null,
                null,
                List.of(),
                ROUTED));
    assertThat(anthropic.messageHeaders("X-Stage-Input")).containsExactly("stories=2");
  }
}
