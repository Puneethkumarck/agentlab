package com.agentlab.newsdesk.infrastructure.engine;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.NOTHING_IN_SCOPE;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.SUMMARY;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.dayOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.draft;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.reply;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.review;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.story;
import static com.agentlab.newsdesk.test.fixtures.EngineFixtures.engine;
import static com.agentlab.newsdesk.test.fixtures.EngineFixtures.resumable;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.QUIET_DAY;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.repliesThenTransientFailures;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.transientFailures;
import static com.agentlab.platform.advisor.RunBudgetFixtures.withUsage;
import static com.agentlab.platform.test.model.ScriptedChatModel.refusal;
import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.DraftDigest;
import com.agentlab.newsdesk.domain.digest.EditorVerdict;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.exceptions.ModelUnavailableException;
import com.agentlab.platform.advisor.ModelFallbackFixtures.RoutingModel;
import com.agentlab.platform.checkpoint.InMemoryCheckpointStore;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.model.ScriptedChatModel;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.ai.chat.model.ChatResponse;

class EvaluatorWorkflowTest {

  private static final RunId ANY = new RunId(new UUID(0, 0));
  private static final String CHANGE = "Shorten story 1.";

  static Stream<Arguments> runs() {
    var first = text(reply(0, story(SUMMARY, 4)));
    var second = text(reply(0, story(SUMMARY, 2)));
    var third = text(reply(0, story(SUMMARY, 1)));
    var invalid = text(reply(0, story(SUMMARY, 99)));
    var nothing = text(NOTHING_IN_SCOPE);
    var day = dayOf(QUIET_DAY);
    var firstDigest = new DraftDigest(List.of(draft(4)), 0).citing(day, true);
    var secondDigest = new DraftDigest(List.of(draft(2)), 0).citing(day, true);
    var thirdDigest = new DraftDigest(List.of(draft(1)), 0).citing(day, true);
    return Stream.of(
        arguments(
            List.of(first, text(review(8, CHANGE))),
            new DigestRun.Answered(ANY, firstDigest, new EditorVerdict(true, 8, 0))),
        arguments(
            List.of(first, text(review(5, CHANGE)), second, text(review(10))),
            new DigestRun.Answered(ANY, secondDigest, new EditorVerdict(true, 10, 1))),
        arguments(
            List.of(
                first,
                text(review(6, CHANGE)),
                second,
                text(review(7, CHANGE)),
                third,
                text(review(7, CHANGE))),
            new DigestRun.Answered(ANY, thirdDigest, new EditorVerdict(false, 7, 2))),
        arguments(
            List.of(
                first,
                text(review(7, CHANGE)),
                second,
                text(review(4, CHANGE)),
                third,
                text(review(5, CHANGE))),
            new DigestRun.Answered(ANY, firstDigest, new EditorVerdict(false, 7, 2))),
        arguments(
            List.of(
                first,
                text(review(5, CHANGE)),
                first,
                text(review(6, CHANGE)),
                first,
                text(review(6, CHANGE))),
            new DigestRun.Answered(ANY, firstDigest, new EditorVerdict(false, 6, 2))),
        arguments(
            List.of(first, text(review(4)), text(review(9, CHANGE))),
            new DigestRun.Answered(ANY, firstDigest, new EditorVerdict(true, 9, 0))),
        arguments(List.of(nothing), new DigestRun.NotFound(ANY)),
        arguments(
            List.of(first, text(review(3, CHANGE)), nothing),
            new DigestRun.Answered(ANY, firstDigest, new EditorVerdict(false, 3, 1))),
        arguments(
            List.of(first, text(review(4, CHANGE)), second, text(review(3, CHANGE)), nothing),
            new DigestRun.Answered(ANY, firstDigest, new EditorVerdict(false, 4, 2))),
        arguments(List.of(invalid, invalid), new DigestRun.InvalidAnswer(ANY, "draft")),
        arguments(
            List.of(first, text(review(0, CHANGE)), text(review(11))),
            new DigestRun.InvalidAnswer(ANY, "edit")),
        arguments(
            List.of(first, text(review(5, CHANGE)), invalid, invalid),
            new DigestRun.InvalidAnswer(ANY, "rewrite")),
        arguments(List.of(first, refusal()), new DigestRun.Stopped(ANY, RunOutcome.MODEL_REFUSED)),
        arguments(
            List.of(first, withUsage(text(review(10)), 200_000, 10)),
            new DigestRun.Stopped(ANY, RunOutcome.BUDGET_EXHAUSTED)));
  }

  @ParameterizedTest
  @MethodSource("runs")
  void shouldEndInTheStateItsDraftsAndReviewsReached(
      List<ChatResponse> replies, DigestRun expected) {
    // given
    var model = ScriptedChatModel.replying(replies);
    var engine = engine(model);

    // when
    var run = engine.digest(dayOf(QUIET_DAY), Variant.EVALUATOR_OPTIMIZER, false).run();

    // then
    assertThat(run)
        .usingRecursiveComparison()
        .withStrictTypeChecking()
        .ignoringFields("runId")
        .isEqualTo(expected);
    assertThat(model.prompts()).hasSameSizeAs(replies);
  }

  @Test
  void shouldFinishAResumedRunThatRepeatsTheCallsOfTheFallbackModel() {
    // given
    var draft = text(reply(0, story(SUMMARY, 4)));
    var strict = text(review(5, CHANGE));
    var broken = text("{}");
    var ended = new InMemoryCheckpointStore();
    var primary = ScriptedChatModel.scripted(transientFailures(4));
    var fallback =
        ScriptedChatModel.scripted(
            repliesThenTransientFailures(4, draft, strict, draft, strict, draft));
    var outage =
        catchThrowable(() ->
            engine(new RoutingModel(primary, fallback), ended)
                .digest(dayOf(QUIET_DAY), Variant.EVALUATOR_OPTIMIZER, false));
    var again =
        ScriptedChatModel.replying(
            broken, draft, broken, strict, broken, draft, broken, strict, broken, draft, broken,
            strict);
    var stopped = resumable(ended, ended.released().orElseThrow());

    // when
    var resumed =
        engine(again, stopped).digest(dayOf(QUIET_DAY), Variant.EVALUATOR_OPTIMIZER, false);

    // then
    assertThat(outage).isInstanceOf(ModelUnavailableException.class);
    assertThat(resumed.run().outcome()).isEqualTo(RunOutcome.ANSWERED);
    assertThat(again.prompts()).hasSize(12);
  }
}
