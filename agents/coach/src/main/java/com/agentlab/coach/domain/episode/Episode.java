package com.agentlab.coach.domain.episode;

import static java.util.stream.Collectors.joining;

import com.agentlab.coach.domain.course.Concept;
import com.agentlab.coach.domain.course.Course;

import lombok.Builder;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

@Builder(toBuilder = true)
public record Episode(
    UUID session, Instant closedAt, List<String> concepts, String hard, String nextStep) {

  private static final int MAX_LENGTH = 500;

  public Episode {
    concepts = List.copyOf(concepts);
  }

  public static List<String> problems(
      Course course, List<String> concepts, String hard, String nextStep) {
    var known = course.concepts().stream().map(Concept::id).toList();
    var problems = new ArrayList<String>();
    concepts.stream()
        .distinct()
        .filter(concept -> !known.contains(concept))
        .map("the course has no concept %s"::formatted)
        .forEach(problems::add);
    if (concepts.stream().distinct().count() < concepts.size()) {
      problems.add("concepts names a concept twice");
    }
    if ((hard + nextStep).indexOf('\0') >= 0) {
      problems.add("the episode holds a NUL character");
    }
    if (nextStep.isBlank()) {
      problems.add("nextStep is blank");
    }
    tooLong("hard", hard).ifPresent(problems::add);
    tooLong("nextStep", nextStep).ifPresent(problems::add);
    return List.copyOf(problems);
  }

  public String recallText(Course course) {
    var titles = concepts.stream().map(concept -> course.concept(concept).title() + ".");
    return Stream.concat(titles, Stream.of(hard, nextStep))
        .filter(part -> !part.isBlank())
        .collect(joining(" "));
  }

  private static Optional<String> tooLong(String field, String text) {
    return text.length() > MAX_LENGTH
        ? Optional.of(
            "%s has %d characters; %d is the most".formatted(field, text.length(), MAX_LENGTH))
        : Optional.empty();
  }
}
