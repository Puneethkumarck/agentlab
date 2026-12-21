package com.agentlab.newsdesk.infrastructure.engine;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.dayOf;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.draft;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.grouped;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.storyWith;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.vote;
import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.written;
import static com.agentlab.newsdesk.test.fixtures.EngineFixtures.ballots;
import static com.agentlab.newsdesk.test.fixtures.EngineFixtures.engine;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.ORDINARY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.QUIET_DAY;
import static com.agentlab.platform.test.model.ScriptedChatModel.refusal;
import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.DraftDigest;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.test.model.OverlappingModel;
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
  void shouldNeverHaveMoreCallsInFlightThanTheCap() {
    // given
    var model = new OverlappingModel(4, text(vote(false)));
    var engine = engine(model, new InMemoryCheckpointStore(), 4);

    // when
    engine.digest(dayOf(ORDINARY_DAY), Variant.PARALLEL, false);

    // then
    assertThat(model.calls()).isEqualTo(30);
    assertThat(model.peak()).isEqualTo(4);
  }
}
