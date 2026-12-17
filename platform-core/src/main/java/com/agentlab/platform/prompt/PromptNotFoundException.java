package com.agentlab.platform.prompt;

public class PromptNotFoundException extends RuntimeException {

  private PromptNotFoundException(String message) {
    super(message);
  }

  public static PromptNotFoundException atVersion(String id, String version, String path) {
    return new PromptNotFoundException(
        "No prompt %s at version %s (%s)".formatted(id, version, path));
  }
}
