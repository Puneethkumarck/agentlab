package com.agentlab.coach.test.eval;

import static com.agentlab.coach.test.fixtures.CourseFixtures.kiteCourse;
import static com.agentlab.coach.test.fixtures.ScenarioFixtures.scenario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.coach.test.eval.Expectation.Rating;
import com.agentlab.coach.test.eval.Scenario.Kind;
import com.agentlab.coach.test.eval.Scenario.ReviewAnswer;
import com.agentlab.coach.test.eval.Scenario.Step;
import com.agentlab.coach.test.eval.Scenario.StudySession;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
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
        scenarios:
          - id: calm
            kind: fact_recalled
            sessions:
              - steps:
                  - message: What is wind?
                    expect: {outcome: ANSWERED, concepts: [wind]}
              - after: P3D
                steps:
                  - answer: {question: launch-stand, text: Back to the wind, hint: true}
                    expect: {rating: again, makes: [With your back to the wind]}
        """);
    var question =
        new Step(
            "What is wind?",
            null,
            null,
            Expectation.builder().outcome("ANSWERED").concepts(List.of("wind")).build());
    var review =
        new Step(
            null,
            null,
            new ReviewAnswer("launch-stand", "Back to the wind", true),
            Expectation.builder()
                .rating(Rating.AGAIN)
                .makes(List.of("With your back to the wind"))
                .build());
    var expected =
        new Scenario(
            "calm",
            Kind.FACT_RECALLED,
            null,
            List.of(
                new StudySession(null, null, List.of(question)),
                new StudySession(null, Duration.ofDays(3), List.of(review))));

    // when
    var set = ScenarioSet.load(file);

    // then
    assertThat(set).isEqualTo(new ScenarioSet(List.of(expected)));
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
    var set = new ScenarioSet(List.of(broken));

    // when
    var problems = set.problemsWith(kiteCourse());

    // then
    assertThat(problems).containsExactly("calm: " + problem);
  }

  static Stream<Arguments> shouldNameWhatCannotBeGraded() {
    var wind = Expectation.builder().outcome("ANSWERED").concepts(List.of("wind")).build();
    var back = "With your back to the wind";
    var stand = new ReviewAnswer("launch-stand", "So", false);
    var hinted = new ReviewAnswer("launch-stand", "So", true);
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
            scenario(new Step("Hi", null, null, Expectation.builder().outcome("ANSWERED").build())),
            "it has no expectation beyond outcomes"),
        Arguments.of(
            scenario(new Step("Hi", null, null, wind), new Step("Hi", null, null, null)),
            "a step expects nothing"),
        Arguments.of(
            scenario(new Step("Hi", null, stand, good)), "a step is one message or one answer"),
        Arguments.of(
            scenario(new Step(null, null, null, good)), "a step is one message or one answer"),
        Arguments.of(
            scenario(new Step("Hi", null, null, wind.toBuilder().outcome("DONE").build())),
            "a message expects ANSWERED or NOT_FOUND, not DONE"),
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
            scenario(new Step(null, null, stand, good.toBuilder().makes(null).build())),
            "an answer expects a rating and its key points"),
        Arguments.of(
            scenario(new Step(null, null, stand, good.toBuilder().makes(List.of("Run")).build())),
            "launch-stand has no key point \"Run\""),
        Arguments.of(
            scenario(new Step(null, null, hinted, good)),
            "the key points and the hint make the rating HARD, not GOOD"),
        Arguments.of(
            scenario(
                new Step("Hi", null, null, wind.toBuilder().replyHolds(List.of("tree")).build())),
            "patterns on a reply need a good and a bad reply to try them on"),
        Arguments.of(
            scenario(
                new Step(
                    "Hi",
                    null,
                    null,
                    wind.toBuilder()
                        .replyHolds(List.of("tree"))
                        .goodReply("Look at a Tree")
                        .badReply("A tree, too")
                        .build())),
            "the bad reply meets the patterns"),
        Arguments.of(
            scenario(
                new Step(
                    "Hi",
                    null,
                    null,
                    wind.toBuilder()
                        .replyLacks(List.of("tree"))
                        .goodReply("Look at a tree")
                        .badReply("A tree")
                        .build())),
            "the good reply holds tree"));
  }

  @Test
  void shouldNameAnIdThatIsUsedTwice() {
    // given
    var step =
        new Step(
            "Hi",
            null,
            null,
            Expectation.builder().outcome("ANSWERED").concepts(List.of("wind")).build());
    var set = new ScenarioSet(List.of(scenario(step), scenario(step)));

    // when
    var problems = set.problemsWith(kiteCourse());

    // then
    assertThat(problems).containsExactly("calm: the ID is used twice");
  }
}
