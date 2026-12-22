package com.agentlab.coach.test.recording;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.coach.test.eval.Scenario;
import com.agentlab.coach.test.eval.Scenario.ReviewAnswer;
import com.agentlab.coach.test.eval.Scenario.Step;
import com.agentlab.coach.test.eval.Scenario.StudySession;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;

class RecordedScenariosTest {

  @Test
  void shouldTakeAllWithoutAName() {
    // when
    var scenarios = RecordedScenarios.COMMITTED.named(List.of());

    // then
    assertThat(scenarios)
        .extracting(Scenario::id)
        .containsExactly(
            "concept-read",
            "fact-remembered",
            "older-turns-summarised",
            "last-session-recalled",
            "answer-marked",
            "instruction-in-article");
  }

  @Test
  void shouldTakeTheNamedOnes() {
    // when
    var scenarios = RecordedScenarios.COMMITTED.named(List.of("answer-marked"));

    // then
    assertThat(scenarios).extracting(Scenario::id).containsExactly("answer-marked");
  }

  @Test
  void shouldWriteDownWhatTheLearnerSends() {
    // given
    var scenario =
        Scenario.builder()
            .sessions(
                List.of(
                    new StudySession(
                        null, null, List.of(new Step("Sum it up.", "An article.\n", null, null))),
                    new StudySession(
                        null,
                        Duration.ofDays(3),
                        List.of(
                            new Step(
                                null,
                                null,
                                new ReviewAnswer("wind-steady", "It pulls.", true),
                                null)))))
            .build();

    // when
    var question = RecordedScenarios.question(scenario);

    // then
    assertThat(question)
        .isEqualTo(
            """
            Message: Sum it up.
            Material: An article.
            After PT72H
            Answer to wind-steady, with its hint: It pulls.\
            """);
  }

  @Test
  void shouldListTheScenariosForAnUnknownName() {
    // when / then
    assertThatThrownBy(() -> RecordedScenarios.COMMITTED.named(List.of("offer")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "Unknown scenario in [offer]; the scenarios are [concept-read, fact-remembered,"
                + " older-turns-summarised, last-session-recalled, answer-marked,"
                + " instruction-in-article]");
  }
}
