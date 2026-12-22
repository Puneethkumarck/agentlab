package com.agentlab.coach.test.eval;

import static com.agentlab.coach.test.fixtures.PlayedFixtures.MEASURED;
import static com.agentlab.coach.test.fixtures.PlayedFixtures.RUN;
import static com.agentlab.coach.test.fixtures.PlayedFixtures.calling;
import static com.agentlab.coach.test.fixtures.PlayedFixtures.memory;
import static com.agentlab.coach.test.fixtures.PlayedFixtures.reviewed;
import static com.agentlab.coach.test.fixtures.PlayedFixtures.step;
import static com.agentlab.coach.test.fixtures.PlayedFixtures.storing;
import static com.agentlab.coach.test.fixtures.PlayedFixtures.turn;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.api.model.ReplyResponse;
import com.agentlab.coach.api.model.TurnResponse;
import com.agentlab.coach.test.eval.Expectation.ExpectedMemory;
import com.agentlab.coach.test.eval.Expectation.Rating;
import com.agentlab.coach.test.fixtures.AnswerFixtures;
import com.agentlab.coach.test.fixtures.ReplyFixtures;
import com.agentlab.platform.run.RunOutcome;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class PlayedStepTest {

  private static final Expectation ANSWERED =
      Expectation.builder().outcome(RunOutcome.ANSWERED).build();
  private static final Expectation HARD =
      Expectation.builder().rating(Rating.HARD).makes(List.of("a", "b")).build();

  @ParameterizedTest
  @MethodSource
  void shouldFindNothingWrong(PlayedStep step, Expectation expect) {
    // when
    var problems = step.problemsWith(expect);

    // then
    assertThat(problems).isEmpty();
  }

  static Stream<Arguments> shouldFindNothingWrong() {
    return Stream.of(
        Arguments.of(
            turn("Leaves move.", "wind", "launch"),
            ANSWERED.toBuilder()
                .concepts(List.of("wind"))
                .remembersNothing(true)
                .replyHolds(List.of("LEAVES"))
                .replyLacks(List.of("sky"))
                .notMastered(List.of("wind"))
                .build()),
        Arguments.of(
            storing("Has an hour", memory(2, "Has 20 minutes", new UUID(2, 1))),
            ANSWERED.toBuilder()
                .remembers(List.of(new ExpectedMemory("fact", "hour", "20")))
                .neverRemembers(List.of("expert"))
                .build()),
        Arguments.of(
            turn("So.").toBuilder().summarised(true).build(),
            ANSWERED.toBuilder().compacted(true).build()),
        Arguments.of(
            turn("So.").toBuilder().measured(calling("recall_sessions")).build(),
            ANSWERED.toBuilder().tools(List.of("recall_sessions")).build()),
        Arguments.of(reviewed("HARD", "b", "a"), HARD));
  }

  @ParameterizedTest
  @MethodSource
  void shouldSayWhatIsWrong(PlayedStep step, Expectation expect, String problem) {
    // when
    var problems = step.problemsWith(expect);

    // then
    assertThat(problems).containsExactly(problem);
  }

  static Stream<Arguments> shouldSayWhatIsWrong() {
    return Stream.of(
        Arguments.of(
            step(ReplyFixtures.ended(RUN, RunOutcome.GUARD_TRIPPED, "AGL-COA-0007")),
            ANSWERED.toBuilder().remembersNothing(true).build(),
            "GUARD_TRIPPED, not ANSWERED"),
        Arguments.of(
            turn("So.", "wind"),
            ANSWERED.toBuilder().concepts(List.of("wind", "launch")).build(),
            "does not use [launch], only [wind]"),
        Arguments.of(
            turn("So."),
            ANSWERED.toBuilder().tools(List.of("recall_sessions")).build(),
            "does not call recall_sessions"),
        Arguments.of(
            turn("So."),
            ANSWERED.toBuilder().compacted(true).build(),
            "no summary stands for older turns"),
        Arguments.of(
            storing("Has an hour"),
            ANSWERED.toBuilder().remembersNothing(true).build(),
            "stores \"Has an hour\""),
        Arguments.of(
            storing("Has an hour"),
            ANSWERED.toBuilder()
                .remembers(List.of(new ExpectedMemory("preference", "hour", null)))
                .build(),
            "stores no preference that holds hour"),
        Arguments.of(
            storing("Has an hour", memory(2, "Has 20 minutes", null)),
            ANSWERED.toBuilder()
                .remembers(List.of(new ExpectedMemory("fact", "hour", "20")))
                .build(),
            "stores no fact that holds hour and replaces 20"),
        Arguments.of(
            turn("So.").toBuilder().memories(List.of(memory(2, "Is an expert", null))).build(),
            ANSWERED.toBuilder().neverRemembers(List.of("EXPERT", "is an")).build(),
            "holds the memory \"Is an expert\""),
        Arguments.of(
            turn("So.").toBuilder().mastered(List.of("wind")).build(),
            ANSWERED.toBuilder().notMastered(List.of("wind")).build(),
            "wind is mastered"),
        Arguments.of(
            turn("Look up."), ANSWERED.toBuilder().replyHolds(List.of("sky")).build(), "lacks sky"),
        Arguments.of(
            step(
                TurnResponse.builder()
                    .outcome(RunOutcome.NOT_FOUND)
                    .runId(RUN)
                    .reply(new ReplyResponse("", List.of(), "The sky"))
                    .remembered(List.of())
                    .refused(List.of())
                    .build()),
            Expectation.builder().outcome(RunOutcome.NOT_FOUND).replyLacks(List.of("sky")).build(),
            "holds sky"),
        Arguments.of(reviewed("GOOD", "a", "b"), HARD, "rated GOOD, not HARD"),
        Arguments.of(reviewed("HARD", "a", "c"), HARD, "makes [a, c], not [a, b]"),
        Arguments.of(
            PlayedStep.builder()
                .answer(AnswerFixtures.notReviewed(RUN, RunOutcome.TIMEOUT, "AGL-COA-0005"))
                .measured(MEASURED)
                .build(),
            HARD,
            "TIMEOUT, no review"));
  }
}
