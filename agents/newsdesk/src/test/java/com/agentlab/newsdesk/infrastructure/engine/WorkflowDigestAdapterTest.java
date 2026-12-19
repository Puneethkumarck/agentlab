package com.agentlab.newsdesk.infrastructure.engine;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.NOTHING_IN_SCOPE;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.dayOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.draft;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.drafts;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.grouped;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.reply;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.selected;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storiesCiting;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyWith;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.written;
import static com.agentlab.newsdesk.test.fixtures.EngineFixtures.engine;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.EMPTY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.ORDINARY_DAY;
import static com.agentlab.platform.test.model.ScriptedChatModel.refusal;
import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.DraftDigest;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.model.ScriptedChatModel;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.ai.chat.model.ChatResponse;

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
    var run = engine.digest(dayOf(state), Variant.BASELINE);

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
    var run = engine.digest(dayOf(ORDINARY_DAY), Variant.CHAIN);

    // then
    assertThat(run)
        .usingRecursiveComparison()
        .withStrictTypeChecking()
        .ignoringFields("runId")
        .isEqualTo(expected);
  }
}
