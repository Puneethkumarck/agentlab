package com.agentlab.coach.test.eval;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.coach.domain.course.Course;
import com.agentlab.coach.domain.course.Question;

import lombok.NoArgsConstructor;
import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
final class EvalFiles {

  private static final YAMLMapper YAML =
      YAMLMapper.builder()
          .propertyNamingStrategy(PropertyNamingStrategies.KEBAB_CASE)
          .enable(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS)
          .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
          .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
          .disable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
          .build();

  static <T> T read(Path file, Class<T> type) {
    try {
      return YAML.readValue(Files.readString(file), type);
    } catch (IOException | JacksonException failure) {
      throw new IllegalArgumentException(
          "Cannot read the eval file %s: %s".formatted(file, failure.getMessage()), failure);
    }
  }

  static Optional<Question> question(Course course, @Nullable String id) {
    return course.concepts().stream()
        .flatMap(concept -> concept.questions().stream())
        .filter(question -> question.id().equals(id))
        .findFirst();
  }

  static List<String> foreignKeyPoints(Question question, List<String> keyPoints) {
    return keyPoints.stream()
        .filter(keyPoint -> !question.keyPoints().contains(keyPoint))
        .map(keyPoint -> "%s has no key point \"%s\"".formatted(question.id(), keyPoint))
        .toList();
  }
}
