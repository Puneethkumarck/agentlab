package com.agentlab.coach;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.test.recording.RecordedScenarios;
import com.agentlab.coach.test.recording.RecordingReplay;

import java.util.List;

import org.junit.jupiter.api.Test;

class RecordedReplyBusinessTest {

  @Test
  void shouldEndAsItDidWhenItWasRecorded() {
    // given
    var replay = new RecordingReplay(RecordedScenarios.COMMITTED);

    // when
    var problems = replay.problems("--spring.ai.anthropic.api-key=test-key-not-real");

    // then
    assertThat(problems)
        .isEqualTo(
            RecordedScenarios.COMMITTED.ids().stream()
                .collect(toMap(identity(), id -> List.<String>of())));
  }
}
