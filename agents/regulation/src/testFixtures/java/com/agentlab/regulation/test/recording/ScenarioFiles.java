package com.agentlab.regulation.test.recording;

import com.agentlab.platform.test.recording.ModelRecording;
import com.agentlab.platform.test.recording.ModelRecordings;

import tools.jackson.databind.JsonNode;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

public record ScenarioFiles(Path directory) {

  public static final ScenarioFiles COMMITTED =
      new ScenarioFiles(Path.of("src/businessTest/resources/recordings"));

  public List<RecordedScenario> recorded() {
    return Arrays.stream(RecordedScenario.values())
        .filter(scenario -> Files.exists(file(scenario)))
        .toList();
  }

  public void write(RecordedScenario scenario, List<JsonNode> replies, LocalDate today) {
    ModelRecordings.write(
        directory, ModelRecording.of(scenario.id(), scenario.question(), today, replies));
  }

  public ModelRecording load(RecordedScenario scenario) {
    return ModelRecordings.load(file(scenario));
  }

  private Path file(RecordedScenario scenario) {
    return directory.resolve(scenario.id() + ".json");
  }
}
