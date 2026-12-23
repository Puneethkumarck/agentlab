package com.agentlab.newsdesk.test.fixtures;

import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class CorpusCopy {

  private static final Path FIXTURE_DAYS = Path.of("fixture-days");

  private final Path directory;

  public static CorpusCopy in(Path directory) throws IOException {
    try (var files = Files.walk(FIXTURE_DAYS.resolve("captures"))) {
      for (var file : files.toList()) {
        var copy = directory.resolve(FIXTURE_DAYS.relativize(file));
        if (Files.isDirectory(file)) {
          Files.createDirectories(copy);
        } else {
          Files.copy(file, copy);
        }
      }
    }
    return new CorpusCopy(directory);
  }

  public String setting() {
    return "--newsdesk.corpus.directory=" + directory;
  }

  public void takeAwayFrom(String firstCapture) throws IOException {
    try (var captures = Files.list(directory.resolve("captures"))) {
      for (var capture : captures.toList()) {
        var name = capture.getFileName().toString();
        if (name.compareTo(firstCapture) >= 0) {
          Files.move(capture, directory.resolve(name));
        }
      }
    }
  }

  public void putBack(String capture) throws IOException {
    Files.move(directory.resolve(capture), directory.resolve("captures").resolve(capture));
  }

  public void emptyManifestOf(String capture) throws IOException {
    Files.writeString(manifest(directory, capture), "");
  }

  public void restoreManifestOf(String capture) throws IOException {
    var whole = Files.copy(manifest(FIXTURE_DAYS, capture), directory.resolve("manifest.txt"));
    Files.move(whole, manifest(directory, capture), REPLACE_EXISTING);
  }

  private static Path manifest(Path corpus, String capture) {
    return corpus.resolve("captures").resolve(capture).resolve("manifest.txt");
  }
}
