package com.agentlab.newsdesk.test.fixtures;

import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@RequiredArgsConstructor
public final class CorpusFolder {

  private final Path directory;

  public Path capture(String name, String manifest) throws IOException {
    var folder = Files.createDirectories(directory.resolve("captures").resolve(name));
    return Files.writeString(folder.resolve("manifest.txt"), manifest);
  }

  public Path body(String capture, String feed, String body) throws IOException {
    return Files.writeString(
        directory.resolve("captures").resolve(capture).resolve(feed + ".xml"), body);
  }
}
