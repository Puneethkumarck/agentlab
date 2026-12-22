package com.agentlab.coach.domain.review;

import static java.util.stream.Collectors.collectingAndThen;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toList;

import com.agentlab.coach.domain.course.Concept;
import com.agentlab.coach.domain.course.Course;
import com.agentlab.coach.domain.course.Question;
import com.agentlab.coach.domain.exceptions.QuestionAlreadyAnsweredException;
import com.agentlab.coach.domain.exceptions.QuestionNotAskedException;
import com.agentlab.coach.domain.exceptions.QuestionNotFoundException;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public final class ReviewPlan {

  private final Course course;
  private final Map<String, QuestionReviews> reviewed;

  public ReviewPlan(Course course, List<Review> reviews) {
    this.course = course;
    this.reviewed =
        reviews.stream()
            .collect(
                groupingBy(Review::question, collectingAndThen(toList(), QuestionReviews::new)));
  }

  public NextQuestion next(Instant now) {
    var scheduled =
        everyQuestion()
            .flatMap(asking ->
                reviewsOf(asking).map(reviews -> new Due(asking, reviews.dueAt())).stream())
            .min(Comparator.comparing(Due::at));
    return scheduled
        .filter(due -> !due.at().isAfter(now))
        .map(Due::asking)
        .or(this::firstNew)
        .<NextQuestion>map(NextQuestion.Asked::new)
        .orElseGet(() -> new NextQuestion.NothingDue(scheduled.orElseThrow().at()));
  }

  public Question requireAsked(String question, int number, Instant now) {
    var asking =
        everyQuestion()
            .filter(candidate -> candidate.question().id().equals(question))
            .findFirst()
            .orElseThrow(() -> QuestionNotFoundException.of(question));
    if (number < asking.number()) {
      throw QuestionAlreadyAnsweredException.of(question, number);
    }
    var askedNow =
        reviewsOf(asking)
            .map(reviews -> !reviews.dueAt().isAfter(now))
            .orElseGet(() -> isOpen(course.concept(asking.concept())));
    if (asking.number() != number || !askedNow) {
      throw QuestionNotAskedException.of(question, number);
    }
    return asking.question();
  }

  private Optional<Asking> firstNew() {
    return course.concepts().stream()
        .filter(this::isOpen)
        .flatMap(this::questionsOf)
        .filter(asking -> reviewsOf(asking).isEmpty())
        .findFirst();
  }

  private boolean isOpen(Concept concept) {
    return concept.needs().stream()
        .map(course::concept)
        .allMatch(needed -> questionsOf(needed).anyMatch(asking -> reviewsOf(asking).isPresent()));
  }

  private Stream<Asking> everyQuestion() {
    return course.concepts().stream().flatMap(this::questionsOf);
  }

  private Stream<Asking> questionsOf(Concept concept) {
    return concept.questions().stream()
        .map(question -> new Asking(concept.id(), question, nextNumber(question)));
  }

  private int nextNumber(Question question) {
    return Optional.ofNullable(reviewed.get(question.id()))
        .map(QuestionReviews::nextNumber)
        .orElse(1);
  }

  private Optional<QuestionReviews> reviewsOf(Asking asking) {
    return Optional.ofNullable(reviewed.get(asking.question().id()));
  }

  private record Due(Asking asking, Instant at) {}
}
