package com.agentlab.repodesk.evals;

import com.agentlab.repodesk.test.recording.ModelReplyRecorder;
import com.agentlab.repodesk.test.recording.RecordedScenario;
import com.agentlab.repodesk.test.recording.ScenarioFiles;

import java.time.LocalDate;
import java.time.ZoneOffset;

public final class RecordModelReplies {

  private static final String ANTHROPIC_API = "https://api.anthropic.com";
  private static final String TYPESAFE_API = "https://api.typesafe.ai";

  private RecordModelReplies() {}

  public static void main(String[] args) {
    var recorder =
        new ModelReplyRecorder(
            ANTHROPIC_API, TYPESAFE_API, ScenarioFiles.COMMITTED, LocalDate.now(ZoneOffset.UTC));
    var missed = recorder.record(RecordedScenario.named(args));
    if (!missed.isEmpty()) {
      throw new IllegalStateException(
          "Scenarios not recorded, earlier recordings kept: " + String.join(", ", missed));
    }
  }
}
