package com.agentlab.newsdesk.infrastructure.engine;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.NOTHING_IN_SCOPE;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.dayOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.draft;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.draftOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.drafts;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.grouped;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.reply;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.selected;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storiesCiting;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyWith;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.written;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.writtenStory;
import static com.agentlab.newsdesk.test.fixtures.EngineFixtures.afterTheFirstStage;
import static com.agentlab.newsdesk.test.fixtures.EngineFixtures.engine;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.EMPTY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.ORDINARY_DAY;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.transientFailures;
import static com.agentlab.platform.test.model.ScriptedChatModel.refusal;
import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.agentlab.newsdesk.domain.digest.Category;
import com.agentlab.newsdesk.domain.digest.DigestKey;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.DraftDigest;
import com.agentlab.newsdesk.domain.digest.FinishedRun;
import com.agentlab.newsdesk.domain.digest.StoredDigestRepository;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.exceptions.ModelUnavailableException;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;
import com.agentlab.newsdesk.test.digest.InMemoryStoredDigests;
import com.agentlab.platform.checkpoint.CheckpointStore;
import com.agentlab.platform.checkpoint.InMemoryCheckpointStore;
import com.agentlab.platform.run.PaidUsage;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.model.ScriptedChatModel;
import com.agentlab.platform.test.model.ScriptedChatModel.Turn;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;

class WorkflowDigestAdapterTest {

  private static final RunId ANY = new RunId(new UUID(0, 0));

  static Stream<Arguments> runs() {
    return Stream.of(
        arguments(EMPTY_DAY, List.of(), new DigestRun.NotFound(ANY)),
        arguments(ORDINARY_DAY, List.of(text(NOTHING_IN_SCOPE)), new DigestRun.NotFound(ANY)),
        arguments(
            ORDINARY_DAY,
            List.of(text(reply(0, storiesCiting(1, 2)))),
            new DigestRun.Answered(
                ANY, new DraftDigest(drafts(2), 0).citing(dayOf(ORDINARY_DAY), true))),
        arguments(
            ORDINARY_DAY,
            List.of(text("{}"), text("{}")),
            new DigestRun.InvalidAnswer(ANY, "digest")),
        arguments(
            ORDINARY_DAY,
            List.of(refusal()),
            new DigestRun.Stopped(ANY, RunOutcome.MODEL_REFUSED)));
  }

  static Stream<Arguments> chainRuns() {
    var all = text(selected(1, 2, 3));
    var groups = text(grouped(storyWith(3), storyWith(1, 2)));
    return Stream.of(
        arguments(List.of(text(selected())), new DigestRun.NotFound(ANY)),
        arguments(
            List.of(all, groups, text(written(2))),
            new DigestRun.Answered(
                ANY,
                new DraftDigest(List.of(draft(3), draft(1, 2)), 0)
                    .citing(dayOf(ORDINARY_DAY), false))),
        arguments(
            List.of(text(selected(99)), text(selected(99))),
            new DigestRun.InvalidAnswer(ANY, "select")),
        arguments(
            List.of(all, text(grouped(storyWith(1))), text(grouped(storyWith(1)))),
            new DigestRun.InvalidAnswer(ANY, "group")),
        arguments(
            List.of(all, groups, text(written(1)), text(written(1))),
            new DigestRun.InvalidAnswer(ANY, "write")),
        arguments(List.of(refusal()), new DigestRun.Stopped(ANY, RunOutcome.MODEL_REFUSED)),
        arguments(List.of(all, refusal()), new DigestRun.Stopped(ANY, RunOutcome.MODEL_REFUSED)),
        arguments(
            List.of(all, groups, refusal()), new DigestRun.Stopped(ANY, RunOutcome.MODEL_REFUSED)));
  }

  @ParameterizedTest
  @MethodSource("runs")
  void shouldEndInTheStateItsStageReached(
      NewsDayState state, List<ChatResponse> replies, DigestRun expected) {
    // given
    var engine = engine(ScriptedChatModel.replying(replies));

    // when
    var run = engine.digest(dayOf(state), Variant.BASELINE, false).run();

    // then
    assertThat(run)
        .usingRecursiveComparison()
        .withStrictTypeChecking()
        .ignoringFields("runId")
        .isEqualTo(expected);
  }

  @ParameterizedTest
  @MethodSource("chainRuns")
  void shouldEndAChainInTheStateItsStagesReached(List<ChatResponse> replies, DigestRun expected) {
    // given
    var engine = engine(ScriptedChatModel.replying(replies));

    // when
    var run = engine.digest(dayOf(ORDINARY_DAY), Variant.CHAIN, false).run();

    // then
    assertThat(run)
        .usingRecursiveComparison()
        .withStrictTypeChecking()
        .ignoringFields("runId")
        .isEqualTo(expected);
  }

  static Stream<Arguments> routeRuns() {
    var all = text(selected(1, 2, 3));
    var groups = text(grouped(storyOf(Category.REGULATION, 3), storyOf(Category.TECHNOLOGY, 1, 2)));
    var story = text(writtenStory());
    return Stream.of(
        arguments(List.of(text(selected())), new DigestRun.NotFound(ANY)),
        arguments(
            List.of(all, groups, story, story),
            new DigestRun.Answered(
                ANY,
                new DraftDigest(
                        List.of(
                            draftOf(Category.REGULATION, 3), draftOf(Category.TECHNOLOGY, 1, 2)),
                        0)
                    .citing(dayOf(ORDINARY_DAY), false))),
        arguments(
            List.of(text(selected(99)), text(selected(99))),
            new DigestRun.InvalidAnswer(ANY, "select")),
        arguments(
            List.of(all, text(grouped(storyWith(1))), text(grouped(storyWith(1)))),
            new DigestRun.InvalidAnswer(ANY, "group")),
        arguments(
            List.of(all, groups, text("{}"), text("{}")),
            new DigestRun.InvalidAnswer(ANY, "write-regulation")),
        arguments(
            List.of(all, groups, story, text("{}"), text("{}")),
            new DigestRun.InvalidAnswer(ANY, "write-technology")),
        arguments(
            List.of(all, groups, story, refusal()),
            new DigestRun.Stopped(ANY, RunOutcome.MODEL_REFUSED)));
  }

  @ParameterizedTest
  @MethodSource("routeRuns")
  void shouldEndARouteInTheStateItsStagesReached(List<ChatResponse> replies, DigestRun expected) {
    // given
    var engine = engine(ScriptedChatModel.replying(replies));

    // when
    var run = engine.digest(dayOf(ORDINARY_DAY), Variant.ROUTE, false).run();

    // then
    assertThat(run)
        .usingRecursiveComparison()
        .withStrictTypeChecking()
        .ignoringFields("runId")
        .isEqualTo(expected);
  }

  @Test
  void shouldPlanTheStoriesOfARouteWithTheRequestsOfTheChain() {
    // given
    var chain = ScriptedChatModel.replying(text(selected(3)), refusal());
    var route = ScriptedChatModel.replying(text(selected(3)), refusal());
    engine(chain).digest(dayOf(ORDINARY_DAY), Variant.CHAIN, false);

    // when
    engine(route).digest(dayOf(ORDINARY_DAY), Variant.ROUTE, false);

    // then
    assertThat(route.prompts())
        .hasSize(2)
        .extracting(Prompt::getInstructions)
        .isEqualTo(chain.prompts().stream().map(Prompt::getInstructions).toList());
  }

  static Stream<Arguments> finalReplies() {
    var leaking = text(selected(3).replace("}", ",\"note\":\"jane@example.com\"}"));
    return Stream.of(
        arguments(List.of(text(selected())), RunOutcome.NOT_FOUND),
        arguments(List.of(text("{}"), text("{}")), RunOutcome.INVALID_ANSWER),
        arguments(List.of(leaking), RunOutcome.GUARD_TRIPPED),
        arguments(List.of(refusal()), RunOutcome.MODEL_REFUSED));
  }

  @ParameterizedTest
  @MethodSource("finalReplies")
  void shouldDeleteTheCheckpointsOfARunThatEndedForGood(
      List<ChatResponse> replies, RunOutcome outcome) {
    // given
    var checkpoints = new InMemoryCheckpointStore();
    var engine = engine(ScriptedChatModel.replying(replies), checkpoints);

    // when
    var finished = engine.digest(dayOf(ORDINARY_DAY), Variant.CHAIN, false);

    // then
    assertThat(finished.run().outcome()).isEqualTo(outcome);
    assertThat(checkpoints.isDiscarded()).isTrue();
    assertThat(checkpoints.released()).isEmpty();
  }

  @Test
  void shouldDeleteTheCheckpointsWhenTheRunFailsUnexpectedly() {
    // given
    var checkpoints = new InMemoryCheckpointStore();
    var failure = new IllegalStateException("a bug");
    var engine = engine(ScriptedChatModel.scripted(Turn.failure(failure)), checkpoints);

    // when
    var thrown = catchThrowable(() -> engine.digest(dayOf(ORDINARY_DAY), Variant.CHAIN, false));

    // then
    assertThat(thrown).isNotNull();
    assertThat(checkpoints.isDiscarded()).isTrue();
  }

  static Stream<Arguments> usedUpByTheEarlierRun() {
    return Stream.of(
        arguments(new PaidUsage(5, 100), RunOutcome.STEP_LIMIT, 1),
        arguments(new PaidUsage(1, 1_000_000), RunOutcome.BUDGET_EXHAUSTED, 0));
  }

  @Test
  void shouldResumeAfterTheEarlierRunsStagesAndKeepWhatBothPaid() {
    // given
    var stopped = afterTheFirstStage(new PaidUsage(1, 100));
    var model =
        ScriptedChatModel.scripted(
            Stream.concat(
                    Stream.of(Turn.of(text(grouped(storyWith(3))))),
                    Stream.of(transientFailures(8)))
                .toArray(Turn[]::new));

    // when
    var outage =
        catchThrowable(
            () -> engine(model, stopped).digest(dayOf(ORDINARY_DAY), Variant.CHAIN, false));

    // then
    assertThat(outage).isInstanceOf(ModelUnavailableException.class);
    assertThat(model.prompts()).hasSize(9);
    assertThat(stopped.released()).contains(new PaidUsage(2, 100));
    assertThat(stopped.isDiscarded()).isFalse();
  }

  @ParameterizedTest
  @MethodSource("usedUpByTheEarlierRun")
  void shouldCountTheEarlierRunAgainstTheCaps(PaidUsage earlier, RunOutcome outcome, int calls) {
    // given
    var stopped = afterTheFirstStage(earlier);
    var model = ScriptedChatModel.replying(text(grouped(storyWith(3))), text(written(1)));

    // when
    var finished = engine(model, stopped).digest(dayOf(ORDINARY_DAY), Variant.CHAIN, false);

    // then
    assertThat(finished.run().outcome()).isEqualTo(outcome);
    assertThat(model.prompts()).hasSize(calls);
    assertThat(stopped.isDiscarded()).isTrue();
  }

  @Test
  void shouldClaimNoKeyForADayWithoutItems() {
    // given
    var checkpoints = new InMemoryCheckpointStore();

    // when
    engine(ScriptedChatModel.replying(), checkpoints)
        .digest(dayOf(EMPTY_DAY), Variant.CHAIN, false);

    // then
    assertThat(checkpoints.claims()).isEmpty();
  }

  static Stream<Arguments> storedReplies() {
    return Stream.of(
        arguments(EMPTY_DAY, List.of()),
        arguments(ORDINARY_DAY, List.of(text(selected()))),
        arguments(
            ORDINARY_DAY,
            List.of(text(selected(3)), text(grouped(storyWith(3))), text(written(1)))));
  }

  @ParameterizedTest
  @MethodSource("storedReplies")
  void shouldReturnTheStoredResultToTheSameRequest(NewsDayState state, List<ChatResponse> replies) {
    // given
    var model = ScriptedChatModel.replying(replies);
    var checkpoints = new InMemoryCheckpointStore();
    var engine = engine(model, checkpoints, new InMemoryStoredDigests());
    var first = engine.digest(dayOf(state), Variant.CHAIN, false);
    var claims = checkpoints.claims().size();

    // when
    var again = engine.digest(dayOf(state), Variant.CHAIN, false);

    // then
    assertThat(first.builtAt()).isNull();
    assertThat(again).isEqualTo(new FinishedRun(first.run(), null, InMemoryStoredDigests.BUILT_AT));
    assertThat(model.prompts()).hasSize(replies.size());
    assertThat(checkpoints.claims()).hasSize(claims);
  }

  static Stream<Arguments> repliesNotStored() {
    return finalReplies().filter(arguments -> arguments.get()[1] != RunOutcome.NOT_FOUND);
  }

  @ParameterizedTest
  @MethodSource("repliesNotStored")
  void shouldStoreNoOtherOutcome(List<ChatResponse> replies, RunOutcome outcome) {
    // given
    var stored = new InMemoryStoredDigests();
    var engine = engine(ScriptedChatModel.replying(replies), new InMemoryCheckpointStore(), stored);

    // when
    var finished = engine.digest(dayOf(ORDINARY_DAY), Variant.CHAIN, false);

    // then
    assertThat(finished.run().outcome()).isEqualTo(outcome);
    assertThat(stored.runs()).isEmpty();
  }

  static Stream<Arguments> runsHelpedByTheFallbackModel() {
    var plan = Turn.of(text(grouped(storyWith(3))));
    return Stream.of(
        arguments(
            Variant.CHAIN,
            List.of(Turn.of(text(selected(3)))),
            List.of(plan, Turn.of(text(written(1))))),
        arguments(
            Variant.ORCHESTRATOR_WORKERS, List.of(plan), List.of(Turn.of(text(writtenStory())))));
  }

  @ParameterizedTest
  @MethodSource("runsHelpedByTheFallbackModel")
  void shouldReturnButNotStoreAResultTheFallbackModelHelpedBuild(
      Variant variant, List<Turn> primary, List<Turn> fallback) {
    // given
    var stored = new InMemoryStoredDigests();
    var turns =
        Stream.of(primary.stream(), Stream.of(transientFailures(4)), fallback.stream())
            .flatMap(turn -> turn)
            .toArray(Turn[]::new);
    var engine = engine(ScriptedChatModel.scripted(turns), new InMemoryCheckpointStore(), stored);

    // when
    var finished = engine.digest(dayOf(ORDINARY_DAY), variant, false);

    // then
    assertThat(finished.run().outcome()).isEqualTo(RunOutcome.ANSWERED);
    assertThat(stored.runs()).isEmpty();
  }

  @Test
  void shouldReplaceTheStoredResultWithAFreshOne() {
    // given
    var stored = new InMemoryStoredDigests();
    var model =
        ScriptedChatModel.replying(
            text(selected()), text(selected(3)), text(grouped(storyWith(3))), text(written(1)));
    engine(model, new InMemoryCheckpointStore(), stored)
        .digest(dayOf(ORDINARY_DAY), Variant.CHAIN, false);

    // when
    var fresh =
        engine(model, new InMemoryCheckpointStore(), stored)
            .digest(dayOf(ORDINARY_DAY), Variant.CHAIN, true);

    // then
    assertThat(fresh.run().outcome()).isEqualTo(RunOutcome.ANSWERED);
    assertThat(fresh.builtAt()).isNull();
    assertThat(stored.runs()).containsExactly(fresh.run());
  }

  @Test
  void shouldKeepTheStoredResultWhenAFreshRunFails() {
    // given
    var stored = new InMemoryStoredDigests();
    var model = ScriptedChatModel.replying(text(selected()), refusal());
    var first =
        engine(model, new InMemoryCheckpointStore(), stored)
            .digest(dayOf(ORDINARY_DAY), Variant.CHAIN, false);

    // when
    var fresh =
        engine(model, new InMemoryCheckpointStore(), stored)
            .digest(dayOf(ORDINARY_DAY), Variant.CHAIN, true);

    // then
    assertThat(fresh.run().outcome()).isEqualTo(RunOutcome.MODEL_REFUSED);
    assertThat(stored.runs()).containsExactly(first.run());
  }

  @Test
  void shouldReturnTheResultOfATwinThatEndedBeforeTheClaim() {
    // given
    var stored = new InMemoryStoredDigests();
    var twin = new DigestRun.NotFound(RunId.random());
    var checkpoints = new InMemoryCheckpointStore();
    CheckpointStore afterTheTwin =
        claim -> {
          stored.save(new DigestKey(claim.key().request(), claim.key().versions()), twin);
          return checkpoints.claim(claim);
        };
    var model = ScriptedChatModel.replying();

    // when
    var finished =
        engine(model, afterTheTwin, stored).digest(dayOf(ORDINARY_DAY), Variant.CHAIN, false);

    // then
    assertThat(finished).isEqualTo(new FinishedRun(twin, null, InMemoryStoredDigests.BUILT_AT));
    assertThat(model.prompts()).isEmpty();
    assertThat(checkpoints.isDiscarded()).isTrue();
  }

  @Test
  void shouldLeaveTheKeyResumableWhenTheSecondLookFails() {
    // given
    var stored = mock(StoredDigestRepository.class);
    var stopped = afterTheFirstStage(new PaidUsage(1, 100));
    CheckpointStore thenDatabaseDown =
        claim -> {
          var key = new DigestKey(claim.key().request(), claim.key().versions());
          given(stored.find(key, dayOf(ORDINARY_DAY)))
              .willThrow(new IllegalStateException("database down"));
          return stopped.claim(claim);
        };
    var engine = engine(ScriptedChatModel.replying(), thenDatabaseDown, stored);

    // when
    var thrown = catchThrowable(() -> engine.digest(dayOf(ORDINARY_DAY), Variant.CHAIN, false));

    // then
    assertThat(thrown).hasMessage("database down");
    assertThat(stopped.released()).contains(new PaidUsage(1, 100));
    assertThat(stopped.isDiscarded()).isFalse();
  }
}
