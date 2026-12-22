package com.agentlab.coach.test.recording;

import com.agentlab.coach.test.eval.Scenario;
import com.agentlab.coach.test.eval.Scenario.ReviewAnswer;
import com.agentlab.coach.test.eval.Scenario.Step;
import com.agentlab.coach.test.eval.Scenario.StudySession;
import com.agentlab.coach.test.eval.ScenarioSet;
import com.agentlab.platform.test.recording.ModelRecording;
import com.agentlab.platform.test.recording.ModelRecordings;

import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record RecordedScenarios(ScenarioSet set, Path directory) {

  public static final RecordedScenarios COMMITTED =
      in(Path.of("src/businessTest/resources/recordings"));

  public static RecordedScenarios in(Path directory) {
    return new RecordedScenarios(
        ScenarioSet.load(Path.of("src/testFixtures/recordings/scenarios.yaml")), directory);
  }

  public List<Scenario> named(List<String> ids) {
    var known = ids();
    if (!known.containsAll(ids)) {
      throw new IllegalArgumentException(
          "Unknown scenario in %s; the scenarios are %s".formatted(ids, known));
    }
    return set.scenarios().stream()
        .filter(scenario -> ids.isEmpty() || ids.contains(scenario.id()))
        .toList();
  }

  public List<String> ids() {
    return set.scenarios().stream().map(Scenario::id).map(Objects::requireNonNull).toList();
  }

  public List<String> recorded() {
    try (var files = Files.list(directory)) {
      return files.map(file -> file.getFileName().toString().replace(".json", "")).toList();
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot list " + directory, e);
    }
  }

  public static String question(Scenario scenario) {
    return scenario.sessions().stream()
        .flatMap(RecordedScenarios::lines)
        .collect(Collectors.joining("\n"));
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
        ModelRecording.of(
            Objects.requireNonNull(scenario.id()), question(scenario), today, replies));
  }

  private static Stream<String> lines(StudySession session) {
    return Stream.concat(
        Stream.ofNullable(session.after()).map("After %s"::formatted),
        session.steps().stream().flatMap(RecordedScenarios::lines));
  }

  private static Stream<String> lines(Step step) {
    return Stream.of(
            Stream.ofNullable(step.message()).map("Message: %s"::formatted),
            Stream.ofNullable(step.material()).map(String::strip).map("Material: %s"::formatted),
            Stream.ofNullable(step.answer()).map(RecordedScenarios::line))
        .flatMap(Function.identity());
  }

  private static String line(ReviewAnswer answer) {
    return "Answer to %s%s: %s"
        .formatted(answer.question(), answer.hint() ? ", with its hint" : "", answer.text());
  }
}
