package com.agentlab.newsdesk.infrastructure.engine;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.dayOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.draft;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.grouped;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storiesWith;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyWith;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.writtenStory;
import static com.agentlab.newsdesk.test.fixtures.EngineFixtures.engine;
import static com.agentlab.newsdesk.test.fixtures.EngineFixtures.planAndStories;
import static com.agentlab.newsdesk.test.fixtures.EngineFixtures.planThenStories;
import static com.agentlab.newsdesk.test.fixtures.EngineFixtures.resumable;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.BUSY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.ORDINARY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.QUIET_DAY;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.repliesThenTransientFailures;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.transientFailures;
import static com.agentlab.platform.advisor.RunBudgetFixtures.withUsage;
import static com.agentlab.platform.test.model.ScriptedChatModel.refusal;
import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.DraftDigest;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.exceptions.ModelUnavailableException;
import com.agentlab.newsdesk.test.model.OverlappingModel;
import com.agentlab.newsdesk.test.model.RefusalThenOutageModel;
import com.agentlab.platform.advisor.ModelFallbackFixtures.RoutingModel;
import com.agentlab.platform.audit.AuditEvent;
import com.agentlab.platform.checkpoint.InMemoryCheckpointStore;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.model.ScriptedChatModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.ai.chat.model.ChatResponse;

class OrchestratorWorkflowTest {

  private static final RunId ANY = new RunId(new UUID(0, 0));

  static Stream<Arguments> runs() {
    var plan = text(grouped(storyWith(4), storyWith(2)));
    var story = text(writtenStory());
    var invalid = text("{}");
    var leaking = text("{\"topics\":[\"STABLECOIN\"],\"summary\":\"Ask jane@example.com\"}");
    var answered =
        new DigestRun.Answered(
            ANY, new DraftDigest(List.of(draft(4), draft(2)), 0).citing(dayOf(QUIET_DAY), false));
    return Stream.of(
        arguments(List.of(plan, story, story), answered),
        arguments(
            List.of(text(grouped(storyWith(4, 2), storyWith(2))), plan, story, story), answered),
        arguments(List.of(plan, invalid, story, story), answered),
        arguments(List.of(text(grouped())), new DigestRun.NotFound(ANY)),
        arguments(
            List.of(text(grouped(storyWith(9))), text(grouped(storyWith()))),
            new DigestRun.InvalidAnswer(ANY, "plan")),
        arguments(List.of(plan, invalid, invalid), new DigestRun.InvalidAnswer(ANY, "write-story")),
        arguments(List.of(plan, refusal()), new DigestRun.Stopped(ANY, RunOutcome.MODEL_REFUSED)),
        arguments(List.of(plan, leaking), new DigestRun.Stopped(ANY, RunOutcome.GUARD_TRIPPED)),
        arguments(
            List.of(plan, withUsage(story, 50_000, 10)),
            new DigestRun.Stopped(ANY, RunOutcome.BUDGET_EXHAUSTED)),
        arguments(List.of(plan, story, withUsage(story, 50_000, 10)), answered));
  }

  @ParameterizedTest
  @MethodSource("runs")
  void shouldEndInTheStateItsPlanAndWorkersReached(List<ChatResponse> replies, DigestRun expected) {
    // given
    var model = ScriptedChatModel.replying(replies);
    var engine = engine(model);

    // when
    var run = engine.digest(dayOf(QUIET_DAY), Variant.ORCHESTRATOR_WORKERS, false).run();

    // then
    assertThat(run)
        .usingRecursiveComparison()
        .withStrictTypeChecking()
        .ignoringFields("runId")
        .isEqualTo(expected);
    assertThat(model.prompts()).hasSameSizeAs(replies);
  }

  @Test
  void shouldStartTenWorkersAndNeverMoreAtOnceThanTheCap() {
    // given
    var model = new OverlappingModel(4, planThenStories(grouped(storiesWith(1, 12))));
    var engine = engine(model, new InMemoryCheckpointStore(), 4);

    // when
    engine.digest(dayOf(BUSY_DAY), Variant.ORCHESTRATOR_WORKERS, false);

    // then
    assertThat(model.calls()).isEqualTo(11);
    assertThat(model.peak()).isEqualTo(4);
  }

  @Test
  void shouldEndWithTheFirstFailureWhenAWorkerInFlightMeetsAnOutageAfterIt() {
    // given
    var model = new RefusalThenOutageModel(grouped(storyWith(4), storyWith(2)));
    var checkpoints = new InMemoryCheckpointStore();
    var engine = engine(model, checkpoints, 2, model);

    // when
    var run = engine.digest(dayOf(QUIET_DAY), Variant.ORCHESTRATOR_WORKERS, false).run();

    // then
    assertThat(run.outcome()).isEqualTo(RunOutcome.MODEL_REFUSED);
    assertThat(checkpoints.released()).isEmpty();
  }

  @Test
  void shouldAuditTheInvalidWorkerAsTheEndOfTheRun() {
    // given
    var plan = text(grouped(storyWith(4), storyWith(2)));
    var events = new ArrayList<AuditEvent>();
    var model = ScriptedChatModel.replying(List.of(plan, text("{}"), text("{}")));
    var engine = engine(model, new InMemoryCheckpointStore(), 1, events::add);

    // when
    var run = engine.digest(dayOf(QUIET_DAY), Variant.ORCHESTRATOR_WORKERS, false).run();

    // then
    assertThat(run).isEqualTo(new DigestRun.InvalidAnswer(run.runId(), "write-story"));
    assertThat(events)
        .filteredOn(AuditEvent.RunStopped.class::isInstance)
        .extracting("runId", "outcome")
        .containsExactly(tuple(run.runId().toString(), RunOutcome.INVALID_ANSWER));
  }

  @Test
  void shouldNotAskTheQueuedWorkersAfterAnOutage() {
    // given
    var plan = text(grouped(storiesWith(1, 4)));
    var model = ScriptedChatModel.scripted(repliesThenTransientFailures(8, plan));
    var engine = engine(model);

    // when
    var outage =
        catchThrowable(() -> engine.digest(dayOf(QUIET_DAY), Variant.ORCHESTRATOR_WORKERS, false));

    // then
    assertThat(outage).isInstanceOf(ModelUnavailableException.class);
    assertThat(model.prompts()).hasSize(9);
  }

  @Test
  void shouldFinishAResumedRunThatRepeatsTheWorkOfTheFallbackModel() {
    // given
    var plan = grouped(storiesWith(1, 10));
    var stories = Collections.nCopies(9, writtenStory()).toArray(String[]::new);
    var ended = new InMemoryCheckpointStore();
    var primary = ScriptedChatModel.scripted(transientFailures(4));
    var fallback =
        ScriptedChatModel.scripted(
            repliesThenTransientFailures(
                4, planAndStories(plan, stories).toArray(ChatResponse[]::new)));
    var outage =
        catchThrowable(() ->
            engine(new RoutingModel(primary, fallback), ended)
                .digest(dayOf(ORDINARY_DAY), Variant.ORCHESTRATOR_WORKERS, false));
    var repaired =
        Collections.nCopies(10, List.of("{}", writtenStory())).stream()
            .flatMap(List::stream)
            .toArray(String[]::new);
    var again = ScriptedChatModel.replying(planAndStories(plan, repaired));
    var stopped = resumable(ended, ended.released().orElseThrow());

    // when
    var resumed =
        engine(again, stopped).digest(dayOf(ORDINARY_DAY), Variant.ORCHESTRATOR_WORKERS, false);

    // then
    assertThat(outage).isInstanceOf(ModelUnavailableException.class);
    assertThat(resumed.run().outcome()).isEqualTo(RunOutcome.ANSWERED);
    assertThat(again.prompts()).hasSize(21);
  }
}
