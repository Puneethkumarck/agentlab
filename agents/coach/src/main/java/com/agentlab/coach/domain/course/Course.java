package com.agentlab.coach.domain.course;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.agentlab.coach.domain.exceptions.ConceptNotFoundException;
import com.agentlab.coach.domain.exceptions.CourseMalformedException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

public record Course(String title, List<Concept> concepts) {

  public Course {
    concepts = List.copyOf(concepts);
    if (title.isBlank()) {
      throw CourseMalformedException.withoutTitle();
    }
    if (concepts.isEmpty()) {
      throw CourseMalformedException.withoutConcepts();
    }
    requireUnique("concepts", concepts.stream().map(Concept::id));
    requireUnique(
        "questions",
        concepts.stream().flatMap(concept -> concept.questions().stream()).map(Question::id));
    requireKnownNeeds(concepts);
    requireNoCircle(concepts);
  }

  public Concept concept(String id) {
    return concepts.stream()
        .filter(concept -> concept.id().equals(id))
        .findFirst()
        .orElseThrow(() -> ConceptNotFoundException.of(id));
  }

  private static void requireUnique(String kind, Stream<String> ids) {
    var seen = new HashSet<String>();
    ids.forEach(id -> {
      if (!seen.add(id)) {
        throw CourseMalformedException.repeatedId(kind, id);
      }
    });
  }

  private static void requireKnownNeeds(List<Concept> concepts) {
    var known = concepts.stream().map(Concept::id).toList();
    concepts.forEach(concept ->
        concept.needs().stream()
            .filter(need -> !known.contains(need))
            .findFirst()
            .ifPresent(need -> {
              throw CourseMalformedException.unknownNeed(concept.id(), need);
            }));
  }

  private static void requireNoCircle(List<Concept> concepts) {
    var byId = concepts.stream().collect(toMap(Concept::id, identity()));
    var cleared = new HashSet<String>();
    concepts.forEach(concept -> follow(concept, byId, new LinkedHashSet<>(), cleared));
  }

  private static void follow(
      Concept concept, Map<String, Concept> byId, Set<String> path, Set<String> cleared) {
    if (cleared.contains(concept.id())) {
      return;
    }
    if (!path.add(concept.id())) {
      var walked = new ArrayList<>(path);
      var circle = new ArrayList<>(walked.subList(walked.indexOf(concept.id()), walked.size()));
      circle.add(concept.id());
      throw CourseMalformedException.circle(circle);
    }
    concept.needs().forEach(need -> follow(byId.get(need), byId, path, cleared));
    path.remove(concept.id());
    cleared.add(concept.id());
  }
}
