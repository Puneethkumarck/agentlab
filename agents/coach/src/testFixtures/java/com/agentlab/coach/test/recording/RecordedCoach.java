package com.agentlab.coach.test.recording;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.coach.test.config.StartedCoach;
import com.agentlab.platform.model.AgentModelProperties;

import lombok.NoArgsConstructor;

import java.nio.file.Path;
import java.util.stream.Stream;

@NoArgsConstructor(access = PRIVATE)
final class RecordedCoach {

  static RecordingCheck check(StartedCoach coach) {
    return new RecordingCheck(coach.context().getBean(AgentModelProperties.class).pinnedId());
  }

  static StartedCoach start(String anthropicApi, String... settings) {
    return StartedCoach.measured(
        Path.of("src/testFixtures/course/kites.yaml"),
        Stream.concat(
                Stream.of(
                    "--AGENTLAB_OTLP_ENABLED=false",
                    "--management.tracing.export.enabled=false",
                    "--coach.turn.compaction.above-tokens=1",
                    "--coach.turn.compaction.turns-kept=1",
                    "--spring.ai.anthropic.base-url=" + anthropicApi),
                Stream.of(settings))
            .toArray(String[]::new));
  }
}
