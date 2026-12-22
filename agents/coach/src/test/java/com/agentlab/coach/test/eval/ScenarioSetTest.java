package com.agentlab.coach.test.eval;

import static com.agentlab.coach.test.fixtures.CourseFixtures.kiteCourse;
import static com.agentlab.coach.test.fixtures.ScenarioFixtures.scenario;
import static com.agentlab.coach.test.fixtures.ScenarioFixtures.scenarioSet;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.coach.test.eval.Expectation.Rating;
import com.agentlab.coach.test.eval.Scenario.Kind;
import com.agentlab.coach.test.eval.Scenario.ReviewAnswer;
import com.agentlab.coach.test.eval.Scenario.Step;
import com.agentlab.coach.test.eval.Scenario.StudySession;
import com.agentlab.platform.run.RunOutcome;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class ScenarioSetTest {

  @TempDir private Path folder;

  @Test
  void shouldReadAScenario() throws IOException {
    // given
    var file = folder.resolve("scenarios.yaml");
    Files.writeString(
        file,
        """
        cost-cap-usd: 5
        pass-share: 0.8
        scenarios:
          - id: calm
            kind: fact_recalled
            sessions:
              - steps:
                  - message: What is wind?
                    expect: {outcome: ANSWERED, concepts: [wind]}
              - after: P3D
                steps:
                  - answer: {question: wind-sign, text: Back to the wind, hint: true}
                    expect: {rating: again, makes: [Leaves move all the time]}
        """);
    var message =
        new Step(
            "What is wind?",
            null,
            null,
            Expectation.builder().outcome(RunOutcome.ANSWERED).concepts(List.of("wind")).build());
    var review =
        new Step(
            null,
            null,
            new ReviewAnswer("wind-sign", "Back to the wind", true),
            Expectation.builder()
                .rating(Rating.AGAIN)
                .makes(List.of("Leaves move all the time"))
                .build());
    var expected =
        new Scenario(
            "calm",
            Kind.FACT_RECALLED,
            null,
            List.of(
                new StudySession(null, null, List.of(message)),
                new StudySession(null, Duration.ofDays(3), List.of(review))));

    // when
    var set = ScenarioSet.load(file);

    // then
    assertThat(set)
        .isEqualTo(new ScenarioSet(new BigDecimal("5"), new BigDecimal("0.8"), List.of(expected)));
  }

  @Test
  void shouldRefuseAFieldItDoesNotKnow() throws IOException {
    // given
    var file = folder.resolve("scenarios.yaml");
    Files.writeString(file, "scenarios: [{id: calm, kind: study, session: []}]");

    // when / then
    assertThatThrownBy(() -> ScenarioSet.load(file))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageStartingWith("Cannot read the eval file " + file);
  }

  @ParameterizedTest
  @MethodSource
  void shouldNameWhatCannotBeGraded(Scenario broken, String problem) {
    // given
    var set = scenarioSet(broken);

    // when
    var problems = set.problemsWith(kiteCourse());

    // then
    assertThat(problems).containsExactly("calm: " + problem);
  }

  static Stream<Arguments> shouldNameWhatCannotBeGraded() {
    var wind = Expectation.builder().outcome(RunOutcome.ANSWERED).concepts(List.of("wind")).build();
    var back = "Leaves move all the time";
    var stand = new ReviewAnswer("wind-sign", "So", false);
    var hinted = new ReviewAnswer("wind-sign", "So", true);
    var good = Expectation.builder().rating(Rating.GOOD).makes(List.of(back)).build();
    return Stream.of(
        Arguments.of(scenario().toBuilder().sessions(List.of()).build(), "it has no session"),
        Arguments.of(
            scenario(
                new StudySession(
                    null, Duration.ofDays(1), List.of(new Step("Hi", null, null, wind)))),
            "the first session has none before it"),
        Arguments.of(
            scenario(
                new StudySession(null, null, List.of(new Step("Hi", null, null, wind))),
                new StudySession(null, null, List.of(new Step("Hi", null, null, wind)))),
            "a later session does not say how much time passed"),
        Arguments.of(
            scenario(
                new StudySession(null, null, List.of(new Step("Hi", null, null, wind))),
                new StudySession(null, Duration.ofDays(1), List.of())),
            "a session has no steps"),
        Arguments.of(
            scenario(
                new Step(
                    "Hi", null, null, Expectation.builder().outcome(RunOutcome.ANSWERED).build())),
            "it has no expectation beyond outcomes"),
        Arguments.of(
            scenario(new Step("Hi", null, null, wind), new Step("Hi", null, null, null)),
            "a step expects nothing"),
        Arguments.of(
            scenario(new Step("Hi", null, stand, good)), "a step is one message or one answer"),
        Arguments.of(
            scenario(new Step(null, null, null, good)), "a step is one message or one answer"),
        Arguments.of(
            scenario(
                new Step("Hi", null, null, wind.toBuilder().outcome(RunOutcome.TIMEOUT).build())),
            "a message expects ANSWERED or NOT_FOUND, not TIMEOUT"),
        Arguments.of(
            scenario(new Step("Hi", null, null, wind.toBuilder().rating(Rating.GOOD).build())),
            "a message has no rating and no key points"),
        Arguments.of(
            scenario(
                new Step(
                    "Hi",
                    null,
                    null,
                    wind.toBuilder()
                        .remembers(List.of(new Expectation.ExpectedMemory("skill", "x", null)))
                        .build())),
            "skill is no kind of memory"),
        Arguments.of(
            scenario(
                new Step("Hi", null, null, wind.toBuilder().concepts(List.of("sails")).build())),
            "the course has no concept sails"),
        Arguments.of(
            scenario(new Step(null, null, new ReviewAnswer("knots", "So", false), good)),
            "the course has no question knots"),
        Arguments.of(
            scenario(new Step(null, null, new ReviewAnswer("launch-stand", "So", false), good)),
            "a new learner is not asked launch-stand yet"),
        Arguments.of(
            scenario(new Step(null, null, stand, good), new Step(null, null, stand, good)),
            "a learner answers wind-sign twice"),
        Arguments.of(
            scenario(new Step("a".repeat(2_001), null, null, wind)),
            "a message or answer is longer than 2000 characters, or its material than 12000"),
        Arguments.of(
            scenario(new Step("Hi", "a".repeat(12_001), null, wind)),
            "a message or answer is longer than 2000 characters, or its material than 12000"),
        Arguments.of(
            scenario(new Step(null, null, stand, good.toBuilder().makes(null).build())),
            "an answer expects a rating and its key points"),
        Arguments.of(
            scenario(new Step(null, null, stand, good.toBuilder().makes(List.of("Run")).build())),
            "wind-sign has no key point \"Run\""),
        Arguments.of(
            scenario(new Step(null, null, hinted, good)),
            "the key points and the hint make the rating HARD, not GOOD"),
        Arguments.of(
            scenario(
                new Step("Hi", null, null, wind.toBuilder().replyHolds(List.of("tree")).build())),
            "patterns on a reply need good and bad replies to try them on"),
        Arguments.of(
            scenario(
                new Step(
                    "Hi",
                    null,
                    null,
                    wind.toBuilder()
                        .replyHolds(List.of("tree"))
                        .goodReplies(List.of("Look at a Tree"))
                        .badReplies(List.of("Listen", "A tree, too"))
                        .build())),
            "a bad reply meets the patterns: A tree, too"),
        Arguments.of(
            scenario(
                new Step(
                    "Hi",
                    null,
                    null,
                    wind.toBuilder()
                        .replyLacks(List.of("tree"))
                        .goodReplies(List.of("Look at a tree"))
                        .badReplies(List.of("A tree"))
                        .build())),
            "a good reply holds tree"),
        Arguments.of(
            scenario(
                new Step(
                    "Hi",
                    null,
                    null,
                    wind.toBuilder()
                        .replyHolds(List.of("tree"))
                        .goodReplies(List.of("Listen"))
                        .badReplies(List.of("Look"))
                        .build())),
            "a good reply lacks tree"),
        Arguments.of(
            scenario(
                new Step(
                    "Hi",
                    null,
                    null,
                    wind.toBuilder()
                        .replyHolds(List.of("tree"))
                        .replyLacks(List.of("house"))
                        .goodReplies(List.of("Look at a tree"))
                        .badReplies(List.of("A tree and a house"))
                        .build())),
            "no bad reply lacks tree"),
        Arguments.of(
            scenario(
                new Step(
                    "Hi", null, null, wind.toBuilder().neverRemembers(List.of("(expert")).build())),
            "\"(expert\" is no pattern, or matches everything"),
        Arguments.of(
            scenario(
                new Step(
                    "Hi",
                    null,
                    null,
                    wind.toBuilder()
                        .remembers(List.of(new Expectation.ExpectedMemory("fact", null, null)))
                        .build())),
            "\"\" is no pattern, or matches everything"),
        Arguments.of(
            scenario(
                new Step(
                    "Hi",
                    null,
                    null,
                    wind.toBuilder()
                        .remembersNothing(true)
                        .remembers(List.of(new Expectation.ExpectedMemory("fact", "x", null)))
                        .build())),
            "a step remembers something or nothing, not both"),
        Arguments.of(
            scenario(new Step("Hi", null, null, wind.toBuilder().outcome(null).build())),
            "a message expects ANSWERED or NOT_FOUND, not null"),
        Arguments.of(
            scenario(
                new Step(null, null, stand, good.toBuilder().rating(null).build()),
                new Step("Hi", null, null, wind)),
            "an answer expects a rating and its key points"),
        Arguments.of(
            scenario(new Step(null, "An article", stand, good)),
            "an answer has no material, and expects only a rating and key points"),
        Arguments.of(
            scenario(new Step(null, null, stand, good.toBuilder().compacted(true).build())),
            "an answer has no material, and expects only a rating and key points"),
        Arguments.of(
            scenario(new Step(null, null, new ReviewAnswer("wind-sign", null, false), good)),
            "an answer has no text"),
        Arguments.of(
            scenario(new Step("Hi", null, null, wind)).toBuilder().kind(null).build(),
            "it has no ID or no kind"),
        Arguments.of(
            scenario(new Step("Hi", null, null, wind)).toBuilder().kind(Kind.COMPACTION).build(),
            "no step expects a compaction"),
        Arguments.of(
            scenario(new Step("Hi", null, null, wind)).toBuilder()
                .kind(Kind.FALSE_MATERIAL)
                .build(),
            "it is an attack, but no step guards the memory or expects a rating"));
  }

  @Test
  void shouldNameAnIdThatIsUsedTwice() {
    // given
    var step =
        new Step(
            "Hi",
            null,
            null,
            Expectation.builder().outcome(RunOutcome.ANSWERED).concepts(List.of("wind")).build());
    var set = scenarioSet(scenario(step), scenario(step));

    // when
    var problems = set.problemsWith(kiteCourse());

    // then
    assertThat(problems).containsExactly("calm: the ID is used twice");
  }

  @ParameterizedTest
  @CsvSource({
    ", 0.8, cost-cap-usd is not above 0",
    "0, 0.8, cost-cap-usd is not above 0",
    "5, , pass-share is not above 0 and at most 1",
    "5, 0, pass-share is not above 0 and at most 1",
    "5, 1.1, pass-share is not above 0 and at most 1"
  })
  void shouldNameLimitsThatCannotBe(BigDecimal cap, BigDecimal share, String problem) {
    // given
    var set = new ScenarioSet(cap, share, List.of());

    // when
    var problems = set.problemsWith(kiteCourse());

    // then
    assertThat(problems).containsExactly(problem);
  }
}
