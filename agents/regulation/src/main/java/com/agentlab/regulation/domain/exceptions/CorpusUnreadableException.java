package com.agentlab.regulation.domain.exceptions;

import java.nio.file.Path;

public class CorpusUnreadableException extends InternalException {

  private CorpusUnreadableException(String message) {
    super(message);
  }

  private CorpusUnreadableException(String message, Throwable cause) {
    super(message, cause);
  }

  public static CorpusUnreadableException at(Path file, Exception cause) {
    return new CorpusUnreadableException(
        "Could not read the corpus file %s".formatted(file), cause);
  }

  public static CorpusUnreadableException changed(Path file) {
    return new CorpusUnreadableException(
        "The corpus file %s does not have the SHA-256 its manifest gives".formatted(file));
  }
}
