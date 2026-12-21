package com.agentlab.newsdesk.infrastructure.engine;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.dayOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.draft;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.grouped;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyWith;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.vote;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.written;
import static com.agentlab.newsdesk.test.fixtures.EngineFixtures.ballots;
import static com.agentlab.newsdesk.test.fixtures.EngineFixtures.engine;
import static com.agentlab.newsdesk.test.fixtures.EngineFixtures.resumable;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.ORDINARY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.QUIET_DAY;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.repliesThenTransientFailures;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.replyThenTransientFailures;
import static com.agentlab.platform.advisor.RunBudgetFixtures.withUsage;
import static com.agentlab.platform.test.model.ScriptedChatModel.refusal;
import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.DraftDigest;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.exceptions.ModelUnavailableException;
import com.agentlab.newsdesk.test.model.OverlappingModel;
import com.agentlab.platform.advisor.ModelFallbackFixtures.RoutingModel;
import com.agentlab.platform.checkpoint.InMemoryCheckpointStore;
import com.agentlab.platform.run.PaidUsage;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.model.ScriptedChatModel;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.ai.chat.model.ChatResponse;

class ParallelWorkflowTest {

  private static final RunId ANY = new RunId(new UUID(0, 0));

  static Stream<Arguments> runs() {
    var groups = text(grouped(storyWith(4), storyWith(2)));
    var stories = text(written(2));
    var answered =
        new DigestRun.Answered(
            ANY, new DraftDigest(List.of(draft(4), draft(2)), 0).citing(dayOf(QUIET_DAY), false));
    var leaking = text("{\"inScope\":true,\"note\":\"jane@example.com\"}");
    return Stream.of(
        arguments("nnn yny ynn yyy", List.of(groups, stories), answered),
        arguments("nnn yry nnn yyy", List.of(groups, stories), answered),
        arguments("nnn yxxy nnn yyy", List.of(groups, stories), answered),
        arguments("nnn nyn rnn nny", List.of(), new DigestRun.NotFound(ANY)),
        arguments("yyy yry nrn yyy", List.of(), new DigestRun.InvalidAnswer(ANY, "vote")),
        arguments("yyy yxxy nrn yyy", List.of(), new DigestRun.InvalidAnswer(ANY, "vote")),
        arguments(
            "xxxx xxxx xxxx xxxx", List.of(), new DigestRun.Stopped(ANY, RunOutcome.STEP_LIMIT)),
        arguments(
            "nnn yyn nnn yyy",
            List.of(refusal()),
            new DigestRun.Stopped(ANY, RunOutcome.MODEL_REFUSED)),
        arguments(
            "yy",
            List.of(withUsage(text(vote(true)), 200_000, 10)),
            new DigestRun.Stopped(ANY, RunOutcome.BUDGET_EXHAUSTED)),
        arguments("yy", List.of(leaking), new DigestRun.Stopped(ANY, RunOutcome.GUARD_TRIPPED)));
  }

  @ParameterizedTest
  @MethodSource("runs")
  void shouldEndInTheStateItsVotesAndStagesReached(
      String votes, List<ChatResponse> later, DigestRun expected) {
    // given
    var replies = Stream.concat(Stream.of(ballots(votes)), later.stream()).toList();
    var engine = engine(ScriptedChatModel.replying(replies));

    // when
    var run = engine.digest(dayOf(QUIET_DAY), Variant.PARALLEL, false).run();

    // then
    assertThat(run)
        .usingRecursiveComparison()
        .withStrictTypeChecking()
        .ignoringFields("runId")
        .isEqualTo(expected);
  }

  @Test
  void shouldNeverHaveMoreCallsInFlightThanTheCapOverAllRuns() {
    // given
    var model = new OverlappingModel(4, text(vote(false)));
    var engine = engine(model, new InMemoryCheckpointStore(), 4);
    var other =
        CompletableFuture.runAsync(() -> engine.digest(dayOf(QUIET_DAY), Variant.PARALLEL, false));

    // when
    engine.digest(dayOf(ORDINARY_DAY), Variant.PARALLEL, false);

    // then
    other.join();
    assertThat(model.calls()).isEqualTo(42);
    assertThat(model.peak()).isEqualTo(4);
  }

  @Test
  void shouldNotAskTheQueuedVotesAfterAnOutage() {
    // given
    var model = ScriptedChatModel.scripted(replyThenTransientFailures(text(vote(true)), 8));
    var engine = engine(model);

    // when
    var outage = catchThrowable(() -> engine.digest(dayOf(QUIET_DAY), Variant.PARALLEL, false));

    // then
    assertThat(outage).isInstanceOf(ModelUnavailableException.class);
    assertThat(model.prompts()).hasSize(9);
  }

  @Test
  void shouldFinishAResumedRunThatRepeatsTheVotesOfTheFallbackModel() {
    // given
    var ended = new InMemoryCheckpointStore();
    var primary = ScriptedChatModel.scripted(repliesThenTransientFailures(4, ballots("nnn")));
    var fallback = ScriptedChatModel.scripted(repliesThenTransientFailures(4, ballots("yyy nn")));
    var outage =
        catchThrowable(() ->
            engine(new RoutingModel(primary, fallback), ended)
                .digest(dayOf(QUIET_DAY), Variant.PARALLEL, false));
    var again =
        ScriptedChatModel.replying(
            Stream.concat(
                    Stream.of(ballots("yyy nnn nnn")),
                    Stream.of(text(grouped(storyWith(2))), text(written(1))))
                .toList());
    var stopped = resumable(ended, ended.released().orElseThrow());

    // when
    var resumed = engine(again, stopped).digest(dayOf(QUIET_DAY), Variant.PARALLEL, false);

    // then
    assertThat(outage).isInstanceOf(ModelUnavailableException.class);
    assertThat(ended.released()).contains(new PaidUsage(8, 0));
    assertThat(resumed.run().outcome()).isEqualTo(RunOutcome.ANSWERED);
    assertThat(again.prompts()).hasSize(11);
  }
}
