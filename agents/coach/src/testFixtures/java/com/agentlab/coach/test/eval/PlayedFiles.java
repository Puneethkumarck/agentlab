package com.agentlab.coach.test.eval;

import static com.agentlab.coach.test.fixtures.ReplyFixtures.read;
import static com.agentlab.coach.test.fixtures.ScenarioFixtures.scenario;

import com.agentlab.coach.test.eval.GradedAnswers.GradedAnswer;

import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;

record PlayedFiles(Path folder) {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  Optional<PlayedScenario> scenario(Scenario scenario) {
    return read(file(scenario), PlayedScenario.class);
  }

  Optional<PlayedAnswer> answer(GradedAnswer answer) {
    return read(file(answer), PlayedAnswer.class);
  }

  void save(Scenario scenario, PlayedScenario played) {
    write(file(scenario), played);
  }

  void save(GradedAnswer answer, PlayedAnswer played) {
    write(file(answer), played);
  }

  private static String file(Scenario scenario) {
    return scenario.id() + ".scenario.json";
  }

  private static String file(GradedAnswer answer) {
    return answer.question() + ".answer.json";
  }

  private void write(String file, Object value) {
    try {
      var part = folder.resolve(file + ".part");
      Files.writeString(part, JSON.writerWithDefaultPrettyPrinter().writeValueAsString(value));
      Files.move(part, folder.resolve(file), StandardCopyOption.ATOMIC_MOVE);
    } catch (IOException failure) {
      throw new UncheckedIOException("Cannot save %s in %s".formatted(file, folder), failure);
    }
  }

  private <T> Optional<T> read(String file, Class<T> type) {
    var path = folder.resolve(file);
    if (!Files.exists(path)) {
      return Optional.empty();
    }
    try {
      return Optional.of(JSON.readValue(Files.readString(path), type));
    } catch (IOException failure) {
      throw new UncheckedIOException("Cannot read " + path, failure);
    }
  }
}
