package com.agentlab.coach.domain.review;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

public record QuestionReviews(List<Review> reviews) {

  private static final Duration SOONEST = Duration.ofMinutes(10);
  private static final Duration LATEST = Duration.ofDays(365);
  private static final double SECONDS_PER_DAY = Duration.ofDays(1).toSeconds();

  public QuestionReviews {
    if (reviews.isEmpty()) {
      throw new IllegalArgumentException("A question without a review has no due time");
    }
    reviews = reviews.stream().sorted(Comparator.comparingInt(Review::number)).toList();
  }

  public int nextNumber() {
    return reviews.getLast().number() + 1;
  }

  public Instant dueAt() {
    var first = reviews.getFirst();
    var step = Fsrs7.next(null, first.rating(), 0);
    var last = first;
    for (var review : reviews.subList(1, reviews.size())) {
      step = Fsrs7.next(step.state(), review.rating(), days(last.at(), review.at()));
      last = review;
    }
    return last.at().plus(bounded(step.intervalDays()));
  }

  private static double days(Instant from, Instant to) {
    return Duration.between(from, to).toMillis() / (SECONDS_PER_DAY * 1000);
  }

  private static Duration bounded(double days) {
    var interval = Duration.ofSeconds(Math.round(days * SECONDS_PER_DAY));
    if (interval.compareTo(SOONEST) < 0) {
      return SOONEST;
    }
    return interval.compareTo(LATEST) > 0 ? LATEST : interval;
  }
}
