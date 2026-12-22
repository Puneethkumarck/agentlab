package com.agentlab.regulation.test.eval;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public record ReferenceCheck(long seed, String checkedBy, List<CheckedReference> references) {

  private static final YAMLMapper YAML =
      YAMLMapper.builder()
          .propertyNamingStrategy(PropertyNamingStrategies.KEBAB_CASE)
          .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
          .build();

  public ReferenceCheck {
    references = List.copyOf(references);
  }

  public static ReferenceCheck load(Path file) {
    try {
      return YAML.readValue(Files.readString(file), ReferenceCheck.class);
    } catch (IOException | JacksonException failure) {
      throw new IllegalArgumentException(
          "Cannot read the check %s: %s".formatted(file, failure.getMessage()), failure);
    }
  }
}
