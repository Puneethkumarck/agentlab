package com.agentlab.coach.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.coach.domain.course.Concept;
import com.agentlab.coach.domain.course.Course;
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

  /** The course in src/testFixtures/course/kites.yaml. */
  public static Course kiteCourse() {
    var wind =
        Concept.builder()
            .id("wind")
            .title("Reading the wind")
            .needs(List.of())
            .note(
                "A kite flies when the wind is steady. Leaves that move all the time are a good"
                    + " sign.")
            .questions(
                List.of(
                    Question.builder()
                        .id("wind-sign")
                        .text("How do you see that the wind is right for a kite?")
                        .keyPoints(List.of("Leaves move all the time"))
                        .hint("Look at a tree.")
                        .build(),
                    Question.builder()
                        .id("wind-steady")
                        .text("Why is a gusty wind bad for a kite?")
                        .keyPoints(
                            List.of(
                                "The pull changes all the time",
                                "The kite falls when the wind drops"))
                        .hint("Think of what holds the kite up.")
                        .build()))
            .build();
    var launch =
        Concept.builder()
            .id("launch")
            .title("Launching")
            .needs(List.of("wind"))
            .note("Stand with your back to the wind and let the line out slowly.")
            .questions(
                List.of(
                    Question.builder()
                        .id("launch-stand")
                        .text("How do you stand when you launch a kite?")
                        .keyPoints(List.of("With your back to the wind"))
                        .hint("Where does the wind come from?")
                        .build()))
            .build();
    return new Course("Flying a kite", List.of(wind, launch));
  }

  public static void replaceInFile(Path file, String text, String replacement) throws IOException {
    var before = Files.readString(file);
    if (!before.contains(text)) {
      throw new IllegalArgumentException("%s does not hold '%s'".formatted(file, text));
    }
    Files.writeString(file, before.replace(text, replacement));
  }
}
