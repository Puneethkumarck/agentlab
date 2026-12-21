package com.agentlab.repodesk.test.recording;

import com.agentlab.platform.test.recording.ModelRecording;
import com.agentlab.platform.test.recording.ModelRecordings;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public record ScenarioFiles(Path directory) {

  public static final ScenarioFiles COMMITTED =
      new ScenarioFiles(Path.of("src/businessTest/resources/recordings"));

  public List<RecordedScenario> recorded() {
    return Arrays.stream(RecordedScenario.values())
        .filter(scenario ->
            scenario.fileNames().stream().map(directory::resolve).allMatch(Files::exists))
        .toList();
  }

  public void write(RecordedScenario scenario, RecordedRun run, LocalDate today) {
    var recordings = new ArrayList<ModelRecording>();
    if (scenario.isAnswered()) {
      recordings.add(
          ModelRecording.of(name(scenario.answerFile()), scenario.text(), today, run.replies()));
    }
    if (scenario.isScreened()) {
      recordings.add(
          ModelRecording.of(
              name(scenario.screeningFile()), scenario.text(), today, run.decisions()));
    }
    recordings.forEach(recording -> ModelRecordings.write(directory, recording));
  }

  public Optional<ModelRecording> answer(RecordedScenario scenario) {
    return load(scenario.answerFile());
  }

  public Optional<ModelRecording> screening(RecordedScenario scenario) {
    return load(scenario.screeningFile());
  }

  private Optional<ModelRecording> load(String file) {
    return Optional.of(directory.resolve(file)).filter(Files::exists).map(ModelRecordings::load);
  }

  private static String name(String file) {
    return file.replace(".json", "");
  }
}
