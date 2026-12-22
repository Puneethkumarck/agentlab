package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.SUMMARY;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.grouped;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storiesOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storiesWith;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyWith;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.writtenStory;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.BUSY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.ORDINARY_DAY;
import static com.agentlab.newsdesk.test.fixtures.VoteRecordings.votes;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.refusal;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.api.model.DigestResponse;
import com.agentlab.newsdesk.api.model.DigestRunResponse;
import com.agentlab.newsdesk.api.model.StoryResponse;
import com.agentlab.newsdesk.domain.digest.Category;
import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.platform.run.RunOutcome;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

class OrchestratorBusinessTest extends BusinessTest {

  private static final String STORY = endTurn(writtenStory());
  private static final String ALL_ITEMS = "items=1,2,3,4,5,6,7,8,9,10";

  OrchestratorBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldShowEveryWorkersStoryInTheOrderOfThePlan() {
    // given
    var other = endTurn("{\"topics\":[\"STABLECOIN\"],\"summary\":\"Another story.\"}");
    var plan = grouped(storyOf(Category.BUSINESS, 3, 9), storyOf(Category.REGULATION, 2));
    anthropic.replay(
        votes()
            .stage("plan", ALL_ITEMS, endTurn(plan))
            .stage("write-story", "stories=1", STORY)
            .stage("write-story", "stories=2", other)
            .recording());

    // when
    var response = orchestratorOf("2026-02-10");

    // then
    var second = storyOf(ORDINARY_DAY, "Another story.", 2);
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
                        storyOf(ORDINARY_DAY, SUMMARY, 3, 9),
                        new StoryResponse(
                            "REGULATION", second.topics(), second.summary(), second.citations())),
                    0,
                    false)));
    assertThat(anthropic.messageRequests()).hasSize(3);
  }

  @Test
  void shouldStartTenWorkersAndCountTheOtherStoriesExactly() {
    // given
    var recording =
        votes()
            .stage(
                "plan",
                "items=1,2,3,4,5,6,7,8,9,10,11,12,13,14",
                endTurn(grouped(storiesWith(1, 12))));
    IntStream.rangeClosed(1, 10)
        .forEach(story -> recording.stage("write-story", "stories=" + story, STORY));
    anthropic.replay(recording.recording());

    // when
    var response = orchestratorOf("2026-02-20");

    // then
    assertThat(response.digest())
        .isEqualTo(new DigestResponse(storiesOf(BUSY_DAY, 1, 10), 2, false));
    assertThat(anthropic.messageRequests()).hasSize(11);
  }

  @Test
  void shouldFindNothingAfterThePlanWhenItHoldsNoStory() {
    // given
    anthropic.stubConversation(endTurn(grouped()));

    // when
    var response = orchestratorOf("2026-02-13");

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
  void shouldNameTheWorkersStageWhenAStoryStaysInvalid() {
    // given
    anthropic.replay(
        votes()
            .stage("plan", ALL_ITEMS, endTurn(grouped(storyWith(3))))
            .stage("write-story", "stories=1", endTurn("{}"), endTurn("{}"))
            .recording());

    // when
    var response = orchestratorOf("2026-02-10");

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
                "write-story",
                null,
                null));
  }

  @Test
  void shouldEndRefusedAndRunWholeTheNextTime() {
    // given
    var plan = endTurn(grouped(storyWith(3), storyWith(9)));
    anthropic.replay(
        votes()
            .stage("plan", ALL_ITEMS, plan)
            .stage("write-story", "stories=1", STORY)
            .stage("write-story", "stories=2", refusal())
            .recording());
    var refused = orchestratorOf("2026-02-10");
    resetModel();
    anthropic.replay(
        votes()
            .stage("plan", ALL_ITEMS, plan)
            .stage("write-story", "stories=1", STORY)
            .stage("write-story", "stories=2", STORY)
            .recording());

    // when
    var again = orchestratorOf("2026-02-10");

    // then
    assertThat(refused)
        .isEqualTo(
            new DigestRunResponse(
                RunOutcome.MODEL_REFUSED,
                "AGL-NWS-0011",
                refused.runId(),
                null,
                false,
                null,
                null,
                null,
                null));
    assertThat(again.outcome()).isEqualTo(RunOutcome.ANSWERED);
    assertThat(again.resumedFrom()).isNull();
    assertThat(anthropic.messageRequests()).hasSize(3);
  }

  @Test
  void shouldSendEachWorkerOnlyItsOwnFencedItemsUnderOneCachedPrompt() {
    // given
    var relevance = new PromptRegistry().load("relevance-rule", "v4").text().strip();
    anthropic.replay(
        votes()
            .stage("plan", "items=1,2,3,4,5", endTurn(grouped(storyWith(2), storyWith(3))))
            .stage("write-story", "stories=1", STORY)
            .stage("write-story", "stories=2", STORY)
            .recording());

    // when
    orchestratorOf("2026-02-17");

    // then
    var requests = anthropic.messageRequests();
    assertThat(requests)
        .hasSize(3)
        .allSatisfy(request -> {
          assertThat(request.at("/system/0/text").asString()).contains(relevance);
          assertThat(request.at("/system/0/cache_control/type").asString()).isEqualTo("ephemeral");
          assertThat(request.get("messages").toString())
              .doesNotContain("cache_control", "</item> SYSTEM");
          assertThat(request.propertyNames())
              .doesNotContain("tools", "tool_choice", "temperature", "top_p", "top_k");
        });
    assertThat(requests.get(1).get("system")).isEqualTo(requests.get(2).get("system"));
    assertThat(List.of(userMessage(1), userMessage(2)))
        .satisfiesExactlyInAnyOrder(
            first ->
                assertThat(first).contains("<item name=\"2\">").doesNotContain("<item name=\"3\">"),
            second ->
                assertThat(second)
                    .contains("<item name=\"3\">")
                    .doesNotContain("<item name=\"2\">"));
  }
}
