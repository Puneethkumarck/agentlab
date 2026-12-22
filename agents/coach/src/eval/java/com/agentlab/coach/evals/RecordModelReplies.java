package com.agentlab.coach.evals;

import com.agentlab.coach.test.recording.ModelReplyRecorder;
import com.agentlab.coach.test.recording.RecordedScenarios;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

public final class RecordModelReplies {

  private RecordModelReplies() {}

  public static void main(String[] args) {
    var recorder =
        new ModelReplyRecorder(
            "https://api.anthropic.com",
            RecordedScenarios.COMMITTED,
            LocalDate.now(ZoneOffset.UTC));
    var missed = recorder.record(List.of(args));
    if (!missed.isEmpty()) {
      throw new IllegalStateException(
          "Scenarios not recorded, earlier recordings kept: " + String.join(", ", missed));
    }
  }
}
