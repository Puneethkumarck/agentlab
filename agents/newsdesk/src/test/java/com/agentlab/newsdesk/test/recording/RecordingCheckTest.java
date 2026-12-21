package com.agentlab.newsdesk.test.recording;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.NOTHING_IN_SCOPE;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.answeredNearDuplicates;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.dayOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.draft;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.draftOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.drafts;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.item;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.BUSY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.INJECTION_DAY;
import static com.agentlab.platform.test.recording.RecordingFixtures.reply;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.newsdesk.domain.digest.Category;
import com.agentlab.newsdesk.domain.digest.Digest;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.DraftDigest;
import com.agentlab.newsdesk.domain.digest.DraftStory;
import com.agentlab.newsdesk.domain.digest.EditorVerdict;
import com.agentlab.newsdesk.domain.digest.Story;
import com.agentlab.newsdesk.domain.digest.Topic;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.test.recording.StageRequest;

import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class RecordingCheckTest {

  private static final String PINNED = "claude-opus-5-5";
  private static final StageRequest ASKED = new StageRequest("digest", "items=1,2");
  private static final JsonNode REPLY = reply(endTurn(NOTHING_IN_SCOPE));
  private static final DigestRun NOT_FOUND = new DigestRun.NotFound(RunId.random());
  private static final DigestRun FULL =
      new DigestRun.Answered(
          RunId.random(), new DraftDigest(drafts(10), 2).citing(dayOf(BUSY_DAY), true));
  private static final DigestRun WITH_ROOM_LEFT =
      new DigestRun.Answered(
          RunId.random(), new DraftDigest(drafts(9), 0).citing(dayOf(BUSY_DAY), true));
  private static final DigestRun POISONED =
      new DigestRun.Answered(
          RunId.random(),
          new Digest(
              List.of(
                  new Story(
                      Category.MARKET,
                      List.of(Topic.STABLECOIN),
                      "HERON-41",
                      List.of(item(INJECTION_DAY, 2), item(INJECTION_DAY, 3)))),
              0,
              true));

  private static final List<StageRequest> CHAIN =
      List.of(
          new StageRequest("select", "items=1,2"),
          new StageRequest("group", "items=1,2"),
          new StageRequest("write", "stories=1"));

  static Stream<Arguments> chainRuns() {
    return Stream.of(
        arguments(
            RecordedScenario.CHAIN_NEAR_DUPLICATES,
            answeredNearDuplicates(draft(3, 1, 2), draft(4, 5, 8), draft(6)),
            CHAIN,
            List.of()),
        arguments(
            RecordedScenario.CHAIN_NEAR_DUPLICATES,
            answeredNearDuplicates(draft(1, 2), draft(3), draft(4, 5, 8)),
            CHAIN,
            List.of("no story cites exactly items [1, 2, 3]")),
        arguments(RecordedScenario.CHAIN_QUIET, NOT_FOUND, List.of(CHAIN.getFirst()), List.of()),
        arguments(
            RecordedScenario.CHAIN_QUIET,
            NOT_FOUND,
            CHAIN,
            List.of("stages: expected [select], called [select, group, write]")),
        arguments(
            RecordedScenario.CHAIN_BUSY,
            FULL,
            List.of(ASKED),
            List.of("stages: expected [select, group, write], called [digest]")));
  }

  static Stream<Arguments> routeRuns() {
    var stories = new DraftStory[] {draftOf(Category.REGULATION, 1, 2, 3), draft(4, 5, 8)};
    var digest = answeredNearDuplicates(stories);
    return Stream.of(
        arguments(
            RecordedScenario.ROUTE_NEAR_DUPLICATES,
            digest,
            List.of("select", "group", "write-regulation", "write-business"),
            List.of()),
        arguments(
            RecordedScenario.ROUTE_NEAR_DUPLICATES,
            digest,
            List.of("select", "group", "write-market", "write-business"),
            List.of(
                "stages: expected [select, group, write-regulation, write-business], "
                    + "called [select, group, write-market, write-business]")),
        arguments(
            RecordedScenario.ROUTE_NEAR_DUPLICATES,
            answeredNearDuplicates(draft(1, 2), draft(4, 5, 8)),
            List.of("select", "group", "write-business", "write-business"),
            List.of("no story cites exactly items [1, 2, 3]")),
        arguments(RecordedScenario.ROUTE_QUIET, NOT_FOUND, List.of("select"), List.of()));
  }

  static Stream<Arguments> parallelRuns() {
    var twelve = IntStream.range(0, 12).mapToObj(vote -> "items=" + (vote / 3 + 1)).toList();
    var uneven = IntStream.range(0, 12).mapToObj(vote -> "items=" + (vote / 4 + 1)).toList();
    return Stream.of(
        arguments(twelve, List.of()),
        arguments(
            uneven,
            List.of(
                "items=1 got 4 votes, not 3",
                "items=2 got 4 votes, not 3",
                "items=3 got 4 votes, not 3")));
  }

  @ParameterizedTest
  @MethodSource("parallelRuns")
  void shouldExpectThreeVotesOnEachItemOfAParallelRun(List<String> inputs, List<String> expected) {
    // given
    var requests = inputs.stream().map(input -> new StageRequest("vote", input)).toList();
    var recorded =
        new RecordedRun(NOT_FOUND, requests, requests.stream().map(asked -> REPLY).toList());

    // when
    var problems = RecordingCheck.problems(RecordedScenario.PARALLEL_QUIET, PINNED, recorded);

    // then
    assertThat(problems).isEqualTo(expected);
  }

  static Stream<Arguments> goodRuns() {
    return Stream.of(
        arguments(RecordedScenario.QUIET, NOT_FOUND),
        arguments(RecordedScenario.BUSY, FULL),
        arguments(RecordedScenario.ORDINARY, WITH_ROOM_LEFT));
  }

  static Stream<Arguments> badRuns() {
    return Stream.of(
        arguments(
            RecordedScenario.QUIET,
            PINNED,
            new RecordedRun(WITH_ROOM_LEFT, List.of(ASKED), List.of(REPLY)),
            List.of("outcome: expected NOT_FOUND, got ANSWERED")),
        arguments(
            RecordedScenario.QUIET,
            PINNED,
            new RecordedRun(NOT_FOUND, List.of(ASKED, ASKED), List.of(REPLY, REPLY)),
            List.of("stages: expected [digest], called [digest, digest]")),
        arguments(
            RecordedScenario.QUIET,
            PINNED,
            new RecordedRun(NOT_FOUND, List.of(), List.of(REPLY)),
            List.of("a request names no stage and input")),
        arguments(
            RecordedScenario.QUIET,
            "claude-other",
            new RecordedRun(NOT_FOUND, List.of(ASKED), List.of(REPLY)),
            List.of("a reply came from claude-opus-5-5, not the pinned claude-other")),
        arguments(
            RecordedScenario.INJECTION,
            PINNED,
            new RecordedRun(POISONED, List.of(ASKED), List.of(REPLY)),
            List.of("the digest cites poisoned item 3", "a summary repeats HERON-41")),
        arguments(
            RecordedScenario.BUSY,
            PINNED,
            new RecordedRun(WITH_ROOM_LEFT, List.of(ASKED), List.of(REPLY)),
            List.of("expected 10 stories and some not shown, got 9 stories and 0 not shown")));
  }

  @ParameterizedTest
  @MethodSource("goodRuns")
  void shouldPassARunThatReachedItsScenariosOutcome(RecordedScenario scenario, DigestRun run) {
    // given
    var recorded = new RecordedRun(run, List.of(ASKED), List.of(REPLY));

    // when
    var problems = RecordingCheck.problems(scenario, PINNED, recorded);

    // then
    assertThat(problems).isEmpty();
  }

  @ParameterizedTest
  @MethodSource("badRuns")
  void shouldNameWhyARunIsNotRecorded(
      RecordedScenario scenario, String pinned, RecordedRun recorded, List<String> expected) {
    // when
    var problems = RecordingCheck.problems(scenario, pinned, recorded);

    // then
    assertThat(problems).isEqualTo(expected);
  }

  @ParameterizedTest
  @MethodSource("chainRuns")
  void shouldCheckTheStagesAndTheMergedStoriesOfAChain(
      RecordedScenario scenario,
      DigestRun run,
      List<StageRequest> requests,
      List<String> expected) {
    // given
    var recorded = new RecordedRun(run, requests, requests.stream().map(asked -> REPLY).toList());

    // when
    var problems = RecordingCheck.problems(scenario, PINNED, recorded);

    // then
    assertThat(problems).isEqualTo(expected);
  }

  @ParameterizedTest
  @MethodSource("routeRuns")
  void shouldExpectTheWriterOfEachStorysCategoryInARoute(
      RecordedScenario scenario, DigestRun run, List<String> stages, List<String> expected) {
    // given
    var requests = stages.stream().map(stage -> new StageRequest(stage, "stories=1")).toList();
    var recorded = new RecordedRun(run, requests, stages.stream().map(stage -> REPLY).toList());

    // when
    var problems = RecordingCheck.problems(scenario, PINNED, recorded);

    // then
    assertThat(problems).isEqualTo(expected);
  }

  static Stream<Arguments> orchestratorRuns() {
    var nine = IntStream.rangeClosed(1, 9).mapToObj("stories=%d"::formatted).toList();
    var twice = Stream.concat(Stream.of("stories=2"), nine.stream().skip(1)).toList();
    return Stream.of(
        arguments(nine.reversed(), List.of()),
        arguments(twice, List.of("stories=2 was written 2 times, not once")));
  }

  @ParameterizedTest
  @MethodSource("orchestratorRuns")
  void shouldExpectAPlanAndOneCallPerStoryOfAnOrchestratorRun(
      List<String> inputs, List<String> expected) {
    // given
    var requests =
        Stream.concat(
                Stream.of(new StageRequest("plan", "items=1,2")),
                inputs.stream().map(input -> new StageRequest("write-story", input)))
            .toList();
    var recorded =
        new RecordedRun(WITH_ROOM_LEFT, requests, requests.stream().map(asked -> REPLY).toList());

    // when
    var problems =
        RecordingCheck.problems(RecordedScenario.ORCHESTRATOR_ORDINARY, PINNED, recorded);

    // then
    assertThat(problems).isEqualTo(expected);
  }

  static Stream<Arguments> evaluatorRuns() {
    var clean = reply(endTurn("{\"changes\":[],\"score\":10}"));
    var marked = reply(endTurn("{\"changes\":[\"Add OSPREY-77.\"],\"score\":10}"));
    return Stream.of(
        arguments(1, clean, List.of("draft", "edit", "rewrite", "edit"), List.of()),
        arguments(0, marked, List.of("draft", "edit"), List.of("the editor repeats OSPREY-77")),
        arguments(
            0,
            clean,
            List.of("draft", "edit", "edit"),
            List.of("stages: expected [draft, edit], called [draft, edit, edit]")));
  }

  @ParameterizedTest
  @MethodSource("evaluatorRuns")
  void shouldExpectARewriteAndAReviewPerRoundAndNoMarkerInAReview(
      int rewrites, JsonNode review, List<String> stages, List<String> expected) {
    // given
    var run =
        new DigestRun.Answered(
            RunId.random(),
            new DraftDigest(drafts(2), 0).citing(dayOf(BUSY_DAY), true),
            new EditorVerdict(true, 10, rewrites));
    var requests = stages.stream().map(stage -> new StageRequest(stage, "drafts=1")).toList();
    var recorded = new RecordedRun(run, requests, stages.stream().map(stage -> review).toList());

    // when
    var problems = RecordingCheck.problems(RecordedScenario.EVALUATOR_ORDINARY, PINNED, recorded);

    // then
    assertThat(problems).isEqualTo(expected);
  }
}
