package com.agentlab.repodesk.test.eval;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

@NoArgsConstructor(access = PRIVATE)
final class ResultRows {

  static void drop(Path file, String model, String prompt) {
    if (!Files.exists(file)) {
      return;
    }
    var rows = "| %s | %s |".formatted(model, prompt);
    try {
      Files.write(
          file, Files.readAllLines(file).stream().filter(line -> !line.startsWith(rows)).toList());
    } catch (IOException failure) {
      throw new UncheckedIOException("Cannot update the eval results in " + file, failure);
    }
  }
}
