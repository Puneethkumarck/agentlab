package com.agentlab.regulation.evals;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.regulation.test.recording.ModelReplyRecorder;
import com.agentlab.regulation.test.recording.RecordedScenario;
import com.agentlab.regulation.test.recording.ScenarioFiles;

import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.time.ZoneOffset;

@Slf4j
public final class RecordModelReplies {

  private static final String ANTHROPIC_API = "https://api.anthropic.com";

  private RecordModelReplies() {}

  public static void main(String[] args) {
    var scenarios = RecordedScenario.named(args);
    var recorder =
        new ModelReplyRecorder(
            ANTHROPIC_API, ScenarioFiles.COMMITTED, LocalDate.now(ZoneOffset.UTC));
    try (var postgres = SharedPostgres.forThisProgram()) {
      log.info("Recording {} with {}", scenarios, postgres.database().name());
      var missed = recorder.record(scenarios);
      if (!missed.isEmpty()) {
        throw new IllegalStateException(
            "Scenarios not recorded, earlier recordings kept: " + String.join(", ", missed));
      }
    }
  }
}
