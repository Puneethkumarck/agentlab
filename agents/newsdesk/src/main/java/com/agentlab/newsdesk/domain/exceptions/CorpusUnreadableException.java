package com.agentlab.newsdesk.domain.exceptions;

import java.io.IOException;
import java.nio.file.Path;

public class CorpusUnreadableException extends InternalException {

  private CorpusUnreadableException(String message) {
    super(message);
  }

  private CorpusUnreadableException(String message, Throwable cause) {
    super(message, cause);
  }

  public static CorpusUnreadableException at(Path path, IOException cause) {
    return new CorpusUnreadableException(
        "Could not read the news corpus at %s".formatted(path), cause);
  }

  public static CorpusUnreadableException malformedManifest(Path manifest, int line) {
    return new CorpusUnreadableException(
        "Line %d of the capture manifest %s is malformed".formatted(line, manifest));
  }

  public static CorpusUnreadableException emptyManifest(Path manifest) {
    return new CorpusUnreadableException(
        "The capture manifest %s names no feed".formatted(manifest));
  }
}
