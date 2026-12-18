package com.agentlab.platform.test.recording;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

@NoArgsConstructor(access = PRIVATE)
public final class ModelRecordings {

  public static final String RESOURCE_DIR = "recordings";

  private static final JsonMapper JSON = JsonMapper.builder().build();

  public static Path write(Path dir, ModelRecording recording) {
    var file = dir.resolve(recording.scenario() + ".json");
    try {
      Files.createDirectories(dir);
      Files.writeString(
          file, JSON.writerWithDefaultPrettyPrinter().writeValueAsString(recording) + "\n");
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot write recording " + file, e);
    }
    return file;
  }

  public static ModelRecording load(Path file) {
    try {
      return JSON.readValue(Files.readString(file), ModelRecording.class);
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot read recording " + file, e);
    }
  }

  public static ModelRecording resource(String scenario) {
    var name = RESOURCE_DIR + "/" + scenario + ".json";
    try (var in = ModelRecordings.class.getClassLoader().getResourceAsStream(name)) {
      if (in == null) {
        throw new IllegalArgumentException("No recording on the classpath: " + name);
      }
      return JSON.readValue(in, ModelRecording.class);
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot read recording " + name, e);
    }
  }
}
