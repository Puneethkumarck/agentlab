package com.agentlab.research.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@NoArgsConstructor(access = PRIVATE)
public final class RecordingTestFixtures {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  public static JsonNode reply(String body) {
    return JSON.readTree(body);
  }

  public static List<String> fileNames(Path dir) {
    try (var paths = Files.list(dir)) {
      return paths.map(path -> path.getFileName().toString()).toList();
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot list " + dir, e);
    }
  }
}
