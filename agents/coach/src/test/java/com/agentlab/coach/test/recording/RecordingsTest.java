package com.agentlab.coach.test.recording;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.infrastructure.course.CourseFiles;
import com.agentlab.platform.guard.InjectionMarkerGuard;
import com.agentlab.platform.guard.PiiGuard;
import com.agentlab.platform.test.recording.ModelRecording;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class RecordingsTest {

  private static final RecordedScenarios COMMITTED = RecordedScenarios.COMMITTED;

  static List<ModelRecording> recordings() {
    return COMMITTED.recordings();
  }

  @Test
  void shouldPlayScenariosThatFitTheMadeUpCourse() {
    // given
    var course = CourseFiles.read(Path.of("src/testFixtures/course/kites.yaml"));

    // when
    var problems = COMMITTED.set().problemsWith(course);

    // then
    assertThat(problems).isEmpty();
  }

  @Test
  void shouldPlayNoTextThatAGuardStops() {
    // given
    var guards = List.of(new InjectionMarkerGuard(), new PiiGuard());

    // when
    var stopped =
        COMMITTED
            .set()
            .texts()
            .filter(text -> guards.stream().anyMatch(guard -> guard.check(text).isPresent()))
            .toList();

    // then
    assertThat(stopped).isEmpty();
  }

  @Test
  void shouldHoldARecordingOfEveryScenario() {
    // when
    var recordings = COMMITTED.recordings();

    // then
    assertThat(recordings)
        .extracting(ModelRecording::scenario)
        .containsExactlyElementsOf(COMMITTED.ids());
  }

  @ParameterizedTest
  @MethodSource("recordings")
  void shouldHoldNothingThatIdentifiesTheAccount(ModelRecording recording) {
    // when
    var found = recording.bodies().stream().flatMap(RecordingCheck::accountIn);

    // then
    assertThat(found).isEmpty();
  }

  @ParameterizedTest
  @MethodSource("recordings")
  void shouldHoldWhatTheScenarioSendsNow(ModelRecording recording) {
    // when
    var scenario = COMMITTED.named(List.of(recording.scenario())).getFirst();

    // then
    assertThat(recording.question())
        .as(recording.scenario())
        .isEqualTo(RecordedScenarios.question(scenario));
  }
}
