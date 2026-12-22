package com.agentlab.coach.test.recording;

import com.agentlab.coach.test.eval.Scenario;
import com.agentlab.coach.test.eval.ScenarioSet;
import com.agentlab.platform.test.recording.ModelRecording;
import com.agentlab.platform.test.recording.ModelRecordings;

import tools.jackson.databind.JsonNode;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record RecordedScenarios(ScenarioSet set, Path directory) {

  public static final RecordedScenarios COMMITTED =
      in(Path.of("src/businessTest/resources/recordings"));

  public static RecordedScenarios in(Path directory) {
    return new RecordedScenarios(
        ScenarioSet.load(Path.of("src/testFixtures/recordings/scenarios.yaml")), directory);
  }

  public List<Scenario> named(List<String> ids) {
    var known = set.scenarios().stream().map(Scenario::id).toList();
    if (!known.containsAll(ids)) {
      throw new IllegalArgumentException(
          "Unknown scenario in %s; the scenarios are %s".formatted(ids, known));
    }
    return set.scenarios().stream()
        .filter(scenario -> ids.isEmpty() || ids.contains(scenario.id()))
        .toList();
  }

  public List<ModelRecording> recordings() {
    return set.scenarios().stream()
        .map(this::file)
        .filter(Files::exists)
        .map(ModelRecordings::load)
        .toList();
  }

  public Path file(Scenario scenario) {
    return directory.resolve(scenario.id() + ".json");
  }

  void write(Scenario scenario, List<JsonNode> replies, LocalDate today) {
    ModelRecordings.write(
        directory,
        ModelRecording.of(Objects.requireNonNull(scenario.id()), scenario.input(), today, replies));
  }
}
