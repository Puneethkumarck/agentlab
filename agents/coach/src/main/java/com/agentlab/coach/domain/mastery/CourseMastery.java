package com.agentlab.coach.domain.mastery;

import static java.util.stream.Collectors.toMap;

import com.agentlab.coach.domain.course.Concept;
import com.agentlab.coach.domain.course.Course;
import com.agentlab.coach.domain.course.Question;
import com.agentlab.coach.domain.review.Review;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

public final class CourseMastery {

  private static final double MASTERED_FROM = 0.95;
  private static final Comparator<Review> BY_TIME =
      Comparator.comparing(Review::at)
          .thenComparing(Review::question)
          .thenComparing(Review::number);

  private final Course course;
  private final Map<String, List<Double>> byConcept;

  public CourseMastery(Course course, List<Review> reviews) {
    this.course = course;
    this.byConcept =
        course.concepts().stream()
            .collect(toMap(Concept::id, concept -> masteryOf(concept, reviews)));
  }

  public double of(Concept concept) {
    return byConcept.get(concept.id()).getLast();
  }

  public ConceptState state(Concept concept) {
    if (isMastered(concept.id())) {
      return ConceptState.MASTERED;
    }
    return waitsFor(concept).isEmpty() ? ConceptState.READY : ConceptState.WAITING;
  }

  public List<String> waitsFor(Concept concept) {
    return isMastered(concept.id())
        ? List.of()
        : concept.needs().stream().filter(need -> !isMastered(need)).toList();
  }

  public boolean wasOpenedOnce(Concept concept) {
    return concept.needs().stream()
        .allMatch(
            need -> byConcept.get(need).stream().anyMatch(mastery -> mastery >= MASTERED_FROM));
  }

  public Stream<Concept> ready() {
    return course.concepts().stream()
        .filter(concept -> state(concept) == ConceptState.READY)
        .sorted(Comparator.comparingLong(this::openPrerequisites));
  }

  private long openPrerequisites(Concept concept) {
    var prerequisites = new HashSet<String>();
    collect(concept, prerequisites);
    return prerequisites.stream().filter(need -> !isMastered(need)).count();
  }

  private void collect(Concept concept, Set<String> prerequisites) {
    concept.needs().stream()
        .filter(prerequisites::add)
        .forEach(need -> collect(course.concept(need), prerequisites));
  }

  private boolean isMastered(String concept) {
    return byConcept.get(concept).getLast() >= MASTERED_FROM;
  }

  private static List<Double> masteryOf(Concept concept, List<Review> reviews) {
    var questions = concept.questions().stream().map(Question::id).toList();
    return KnowledgeTracing.afterEach(
        reviews.stream()
            .filter(review -> questions.contains(review.question()))
            .sorted(BY_TIME)
            .map(Review::rating)
            .toList());
  }
}
