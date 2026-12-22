package com.agentlab.coach;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.test.recording.RecordedScenarios;
import com.agentlab.coach.test.recording.RecordingReplay;

import org.junit.jupiter.api.Test;

class RecordedReplyBusinessTest {

  @Test
  void shouldEndAsItDidWhenItWasRecorded() {
    // given
    var replay = new RecordingReplay(RecordedScenarios.COMMITTED);

    // when
    var problems = replay.problems("--spring.ai.anthropic.api-key=test-key-not-real");

    // then
    assertThat(problems).containsOnlyKeys(RecordedScenarios.COMMITTED.ids());
    assertThat(problems.values()).allSatisfy(found -> assertThat(found).isEmpty());
  }
}
