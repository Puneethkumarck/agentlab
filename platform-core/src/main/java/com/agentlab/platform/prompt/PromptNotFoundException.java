package com.agentlab.platform.prompt;

public class PromptNotFoundException extends IllegalArgumentException {

  public PromptNotFoundException(String id, String version, String path) {
    super("No prompt %s at version %s (%s)".formatted(id, version, path));
  }
}
