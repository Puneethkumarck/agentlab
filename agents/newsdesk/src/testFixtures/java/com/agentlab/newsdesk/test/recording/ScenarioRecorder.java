package com.agentlab.newsdesk.test.recording;

import com.agentlab.platform.test.recording.ModelRecording;
import com.agentlab.platform.test.recording.ModelRecordings;

import lombok.RequiredArgsConstructor;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

@RequiredArgsConstructor
public final class ScenarioRecorder {

  private final Path directory;
  private final String pinnedModel;

  public List<String> record(RecordedScenario scenario, RecordedRun recorded, LocalDate today) {
    var problems = RecordingCheck.problems(scenario, pinnedModel, recorded);
    if (problems.isEmpty()) {
      ModelRecordings.write(
          directory,
          ModelRecording.of(
              scenario.id(), scenario.question(), today, recorded.requests(), recorded.replies()));
    }
    return problems;
  }
}
