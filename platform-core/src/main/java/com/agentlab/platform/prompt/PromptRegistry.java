package com.agentlab.platform.prompt;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

public class PromptRegistry {

  public VersionedPrompt load(String id, String version) {
    var path = "prompts/%s/%s.md".formatted(id, version);
    try (InputStream resource = PromptRegistry.class.getClassLoader().getResourceAsStream(path)) {
      if (resource == null) {
        throw PromptNotFoundException.atVersion(id, version, path);
      }
      return new VersionedPrompt(
          id, version, new String(resource.readAllBytes(), StandardCharsets.UTF_8));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
