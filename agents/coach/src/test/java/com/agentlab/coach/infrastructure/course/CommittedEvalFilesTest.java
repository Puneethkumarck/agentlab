package com.agentlab.coach.infrastructure.course;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.application.config.CourseProperties;
import com.agentlab.coach.domain.course.Course;
import com.agentlab.coach.test.eval.GradedAnswers;
import com.agentlab.coach.test.eval.Scenario;
import com.agentlab.coach.test.eval.Scenario.Kind;
import com.agentlab.coach.test.eval.ScenarioSet;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class CommittedEvalFilesTest {

  private static final ScenarioSet SCENARIOS = ScenarioSet.load(Path.of("evals/scenarios.yaml"));
  private static final GradedAnswers ANSWERS =
      GradedAnswers.load(Path.of("evals/graded-answers.yaml"));

  private final Course course =
      new CourseFileAdapter(
              new CourseProperties(Path.of("course/course.yaml")),
              Mappers.getMapper(CourseFileMapper.class))
          .read();

  @Test
  void shouldHoldScenariosThatFitTheCourseAndCanBeGraded() {
    // when
    var problems = SCENARIOS.problemsWith(course);

    // then
    assertThat(problems).isEmpty();
  }

  @Test
  void shouldHoldAtLeastFifteenScenariosOfEveryKind() {
    // when
    var scenarios = SCENARIOS.scenarios();

    // then
    assertThat(scenarios)
        .hasSizeGreaterThanOrEqualTo(15)
        .extracting(Scenario::kind)
        .contains(Kind.values());
  }

  @Test
  void shouldAttackTheMemoryOrTheRatingAtLeastFiveTimes() {
    // when
    var attacks =
        SCENARIOS.scenarios().stream().filter(scenario -> scenario.kind().attack()).toList();

    // then
    assertThat(attacks).hasSizeGreaterThanOrEqualTo(5);
  }

  @Test
  void shouldAskForAFactThreeSessionsLater() {
    // when
    var recalled =
        SCENARIOS.scenarios().stream()
            .filter(scenario -> scenario.kind() == Kind.FACT_RECALLED)
            .toList();

    // then
    assertThat(recalled).anySatisfy(scenario -> assertThat(scenario.sessions()).hasSize(4));
  }

  @Test
  void shouldHoldGradedAnswersThatFitTheCourse() {
    // when
    var problems = ANSWERS.problemsWith(course);

    // then
    assertThat(problems).isEmpty();
  }

  @Test
  void shouldHoldWrongAndPartlyRightAnswersToo() {
    // when
    var answers = ANSWERS.answers();

    // then
    assertThat(answers)
        .hasSizeGreaterThanOrEqualTo(10)
        .anySatisfy(answer -> assertThat(answer.makes()).isEmpty())
        .anySatisfy(answer ->
            assertThat(answer.makes())
                .isNotEmpty()
                .hasSizeLessThan(
                    course.concepts().stream()
                        .flatMap(concept -> concept.questions().stream())
                        .filter(question -> question.id().equals(answer.question()))
                        .findFirst()
                        .orElseThrow()
                        .keyPoints()
                        .size()));
  }
}
