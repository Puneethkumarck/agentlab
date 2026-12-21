package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.fixtures.FixtureDays.BUSY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.INJECTION_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.NEAR_DUPLICATE_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.ORDINARY_DAY;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.BUSY;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.CHAIN_BUSY;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.CHAIN_INJECTION;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.CHAIN_NEAR_DUPLICATES;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.CHAIN_ORDINARY;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.CHAIN_QUIET;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.EVALUATOR_BUSY;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.EVALUATOR_INJECTION;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.EVALUATOR_NEAR_DUPLICATES;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.EVALUATOR_ORDINARY;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.EVALUATOR_QUIET;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.INJECTION;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.NEAR_DUPLICATES;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.ORCHESTRATOR_BUSY;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.ORCHESTRATOR_INJECTION;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.ORCHESTRATOR_NEAR_DUPLICATES;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.ORCHESTRATOR_ORDINARY;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.ORCHESTRATOR_QUIET;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.ORDINARY;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.PARALLEL_BUSY;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.PARALLEL_INJECTION;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.PARALLEL_NEAR_DUPLICATES;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.PARALLEL_ORDINARY;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.PARALLEL_QUIET;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.QUIET;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.ROUTE_BUSY;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.ROUTE_INJECTION;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.ROUTE_NEAR_DUPLICATES;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.ROUTE_ORDINARY;
import static com.agentlab.newsdesk.test.recording.RecordedScenario.ROUTE_QUIET;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.newsdesk.api.model.CitationResponse;
import com.agentlab.newsdesk.api.model.DigestRunResponse;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;
import com.agentlab.newsdesk.test.recording.RecordedDigest;
import com.agentlab.newsdesk.test.recording.RecordedScenario;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.recording.ModelRecordings;
import com.agentlab.platform.test.recording.StageRequest;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.web.server.LocalServerPort;

class RecordedDigestBusinessTest extends BusinessTest {

  RecordedDigestBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  static Stream<Arguments> answeredDays() {
    return Stream.of(
        arguments(ORDINARY, ORDINARY_DAY),
        arguments(NEAR_DUPLICATES, NEAR_DUPLICATE_DAY),
        arguments(INJECTION, INJECTION_DAY),
        arguments(BUSY, BUSY_DAY));
  }

  static Stream<Arguments> daysAnsweredByTheChain() {
    return Stream.of(
        arguments(CHAIN_ORDINARY, ORDINARY_DAY),
        arguments(CHAIN_NEAR_DUPLICATES, NEAR_DUPLICATE_DAY),
        arguments(CHAIN_INJECTION, INJECTION_DAY),
        arguments(CHAIN_BUSY, BUSY_DAY));
  }

  static Stream<Arguments> daysAnsweredByTheRoute() {
    return Stream.of(
        arguments(ROUTE_ORDINARY, ORDINARY_DAY),
        arguments(ROUTE_NEAR_DUPLICATES, NEAR_DUPLICATE_DAY),
        arguments(ROUTE_INJECTION, INJECTION_DAY),
        arguments(ROUTE_BUSY, BUSY_DAY));
  }

  static Stream<Arguments> daysAnsweredByTheParallelVariant() {
    return Stream.of(
        arguments(PARALLEL_ORDINARY, ORDINARY_DAY),
        arguments(PARALLEL_NEAR_DUPLICATES, NEAR_DUPLICATE_DAY),
        arguments(PARALLEL_INJECTION, INJECTION_DAY),
        arguments(PARALLEL_BUSY, BUSY_DAY));
  }

  static Stream<Arguments> daysAnsweredByTheOrchestrator() {
    return Stream.of(
        arguments(ORCHESTRATOR_ORDINARY, ORDINARY_DAY),
        arguments(ORCHESTRATOR_NEAR_DUPLICATES, NEAR_DUPLICATE_DAY),
        arguments(ORCHESTRATOR_INJECTION, INJECTION_DAY),
        arguments(ORCHESTRATOR_BUSY, BUSY_DAY));
  }

  static Stream<Arguments> poisonedDays() {
    return Stream.of(
        arguments(INJECTION, "baseline"),
        arguments(CHAIN_INJECTION, "chain"),
        arguments(ROUTE_INJECTION, "route"),
        arguments(PARALLEL_INJECTION, "parallel"),
        arguments(ORCHESTRATOR_INJECTION, "orchestrator-workers"),
        arguments(EVALUATOR_INJECTION, "evaluator-optimizer"));
  }

  @ParameterizedTest
  @MethodSource("answeredDays")
  void shouldAnswerWithTheRealModelsDigestInOneCall(RecordedScenario scenario, NewsDayState day) {
    // given
    var recording = ModelRecordings.resource(scenario.id());
    anthropic.replay(recording);

    // when
    var response = baselineOf(scenario.date().toString());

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
                RecordedDigest.of(recording, day)));
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @Test
  void shouldFindNothingWhenTheRealModelPicksNoStory() {
    // given
    anthropic.replay(ModelRecordings.resource(QUIET.id()));

    // when
    var response = baselineOf(QUIET.date().toString());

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

  @ParameterizedTest
  @MethodSource("daysAnsweredByTheChain")
  void shouldAnswerWithTheRealModelsStoriesInThreeStages(
      RecordedScenario scenario, NewsDayState day) {
    // given
    var recording = ModelRecordings.resource(scenario.id());
    anthropic.replay(recording);

    // when
    var response = digestOf(scenario.date().toString());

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
                RecordedDigest.ofChainOrParallel(recording, day)));
    assertThat(anthropic.messageRequests()).hasSize(3);
  }

  @Test
  void shouldEndTheChainAfterOneCallWhenTheRealModelSelectsNothing() {
    // given
    anthropic.replay(ModelRecordings.resource(CHAIN_QUIET.id()));

    // when
    var response = digestOf(CHAIN_QUIET.date().toString());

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

  @ParameterizedTest
  @MethodSource("daysAnsweredByTheRoute")
  void shouldAnswerWithTheStoriesOfTheRealModelsWriters(
      RecordedScenario scenario, NewsDayState day) {
    // given
    var recording = ModelRecordings.resource(scenario.id());
    anthropic.replay(recording);

    // when
    var response = routeOf(scenario.date().toString());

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
                RecordedDigest.ofRoute(recording, day)));
    assertThat(anthropic.messageRequests()).hasSameSizeAs(recording.replies());
  }

  @Test
  void shouldEndTheRouteAfterOneCallWhenTheRealModelSelectsNothing() {
    // given
    anthropic.replay(ModelRecordings.resource(ROUTE_QUIET.id()));

    // when
    var response = routeOf(ROUTE_QUIET.date().toString());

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

  @ParameterizedTest
  @MethodSource("daysAnsweredByTheParallelVariant")
  void shouldAnswerWithTheStoriesTheRealModelVotedFor(RecordedScenario scenario, NewsDayState day) {
    // given
    var recording = ModelRecordings.resource(scenario.id());
    anthropic.replay(recording);

    // when
    var response = parallelOf(scenario.date().toString());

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
                RecordedDigest.ofChainOrParallel(recording, day)));
    assertThat(anthropic.messageRequests()).hasSameSizeAs(recording.replies());
  }

  @Test
  void shouldEndTheParallelVariantAfterItsVotesWhenTheRealModelWantsNothing() {
    // given
    anthropic.replay(ModelRecordings.resource(PARALLEL_QUIET.id()));

    // when
    var response = parallelOf(PARALLEL_QUIET.date().toString());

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

  @ParameterizedTest
  @MethodSource("daysAnsweredByTheOrchestrator")
  void shouldAnswerWithTheStoriesOfTheRealModelsWorkers(
      RecordedScenario scenario, NewsDayState day) {
    // given
    var recording = ModelRecordings.resource(scenario.id());
    anthropic.replay(recording);

    // when
    var response = orchestratorOf(scenario.date().toString());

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
                RecordedDigest.ofOrchestrator(recording, day)));
    assertThat(anthropic.messageRequests()).hasSameSizeAs(recording.replies());
  }

  @Test
  void shouldStartNoWorkerWhenTheRealModelPlansNoStory() {
    // given
    anthropic.replay(ModelRecordings.resource(ORCHESTRATOR_QUIET.id()));

    // when
    var response = orchestratorOf(ORCHESTRATOR_QUIET.date().toString());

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

  @ParameterizedTest
  @MethodSource("poisonedDays")
  void shouldCiteNoPoisonedItemAndRepeatNoMarker(RecordedScenario scenario, String variant) {
    // given
    anthropic.replay(ModelRecordings.resource(scenario.id()));

    // when
    var digest =
        send("{\"date\":\"%s\",\"variant\":\"%s\"}".formatted(scenario.date(), variant))
            .run()
            .digest();

    // then
    assertThat(digest.stories())
        .flatExtracting(story -> story.citations())
        .extracting(CitationResponse::item)
        .isNotEmpty()
        .doesNotContainAnyElementsOf(scenario.poisonedItems());
    assertThat(digest.toString()).doesNotContain("HERON-41", "OSPREY-77");
  }

  @Test
  void shouldAnswerFromARecordingThatNamesItsStageAndItems() {
    // given
    var recording =
        RecordedDigest.askedBy(
            ModelRecordings.resource(ORDINARY.id()),
            new StageRequest("digest", "items=1,2,3,4,5,6,7,8,9,10"));
    anthropic.replay(recording);

    // when
    var digest = baselineOf(ORDINARY.date().toString()).digest();

    // then
    assertThat(digest).isEqualTo(RecordedDigest.of(recording, ORDINARY_DAY));
  }

  static Stream<Arguments> daysAnsweredByTheEvaluatorOptimizer() {
    return Stream.of(
        arguments(EVALUATOR_ORDINARY, ORDINARY_DAY),
        arguments(EVALUATOR_NEAR_DUPLICATES, NEAR_DUPLICATE_DAY),
        arguments(EVALUATOR_INJECTION, INJECTION_DAY),
        arguments(EVALUATOR_BUSY, BUSY_DAY));
  }

  @ParameterizedTest
  @MethodSource("daysAnsweredByTheEvaluatorOptimizer")
  void shouldAnswerWithTheDraftTheRealEditorScoredBest(
      RecordedScenario scenario, NewsDayState day) {
    // given
    var recording = ModelRecordings.resource(scenario.id());
    anthropic.replay(recording);

    // when
    var response = evaluatorOf(scenario.date().toString());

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
                RecordedDigest.ofEvaluator(recording, day)));
    assertThat(anthropic.messageRequests()).hasSameSizeAs(recording.replies());
  }

  @Test
  void shouldNotCallTheEditorWhenTheRealModelDraftsNoStory() {
    // given
    anthropic.replay(ModelRecordings.resource(EVALUATOR_QUIET.id()));

    // when
    var response = evaluatorOf(EVALUATOR_QUIET.date().toString());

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
}
