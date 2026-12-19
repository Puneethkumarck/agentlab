package com.agentlab.newsdesk.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@NoArgsConstructor(access = PRIVATE)
public final class RecordingTestFixtures {

  public static List<String> fileNames(Path dir) {
    try (var paths = Files.list(dir)) {
      return paths.map(path -> path.getFileName().toString()).toList();
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot list " + dir, e);
    }
  }
}
