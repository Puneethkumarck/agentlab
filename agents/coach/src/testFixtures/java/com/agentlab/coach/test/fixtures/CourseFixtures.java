package com.agentlab.coach.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.coach.domain.course.Concept;
import com.agentlab.coach.domain.course.Question;

import lombok.NoArgsConstructor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@NoArgsConstructor(access = PRIVATE)
public final class CourseFixtures {

  public static Concept concept(String id, String... needs) {
    return Concept.builder()
        .id(id)
        .title("Title of " + id)
        .needs(List.of(needs))
        .note("Note of " + id)
        .questions(List.of(question(id + "-q")))
        .build();
  }

  public static Question question(String id) {
    return Question.builder()
        .id(id)
        .text("Text of " + id)
        .keyPoints(List.of("Key point of " + id))
        .hint("Hint of " + id)
        .build();
  }

  public static void replaceInFile(Path file, String text, String replacement) throws IOException {
    var before = Files.readString(file);
    if (!before.contains(text)) {
      throw new IllegalArgumentException("%s does not hold '%s'".formatted(file, text));
    }
    Files.writeString(file, before.replace(text, replacement));
  }
}
