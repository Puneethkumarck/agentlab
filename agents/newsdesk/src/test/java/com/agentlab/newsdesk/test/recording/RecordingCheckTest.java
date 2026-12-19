package com.agentlab.newsdesk.test.recording;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.NOTHING_IN_SCOPE;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.dayOf;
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
import com.agentlab.newsdesk.domain.digest.Story;
import com.agentlab.newsdesk.domain.digest.Topic;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.test.recording.StageRequest;

import tools.jackson.databind.JsonNode;

import java.util.List;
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
            List.of("expected 1 reply, got 2")),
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
}
