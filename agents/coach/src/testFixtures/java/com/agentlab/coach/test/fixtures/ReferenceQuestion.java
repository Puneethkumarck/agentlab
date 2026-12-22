package com.agentlab.coach.test.fixtures;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toList;

import com.agentlab.coach.domain.review.Fsrs7;
import com.agentlab.coach.domain.review.Fsrs7.Step;
import com.agentlab.coach.domain.review.Rating;
import com.agentlab.coach.domain.review.RecallState;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.springframework.core.io.ClassPathResource;

public record ReferenceQuestion(int number, List<ReferenceReview> reviews) {

  private static final String FILE = "fsrs7-reference.csv";
  private static final double TOLERANCE = 0.001;
  private static final double ONE_SECOND = 1.0 / 86_400;

  public static Stream<ReferenceQuestion> all() {
    try {
      return new ClassPathResource(FILE)
              .getContentAsString(StandardCharsets.UTF_8)
              .lines()
              .skip(1)
              .map(line -> line.split(","))
              .collect(
                  groupingBy(
                      row -> Integer.valueOf(row[0]),
                      TreeMap::new,
                      mapping(ReferenceReview::of, toList())))
              .entrySet()
              .stream()
              .map(question -> new ReferenceQuestion(question.getKey(), question.getValue()));
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
  }

  public static boolean isClose(double actual, double expected) {
    return Math.abs(actual - expected) <= Math.abs(expected) * TOLERANCE;
  }

  public static boolean isCloseInterval(Object actual, Object expected) {
    return actual instanceof Double days
        && expected instanceof Double wanted
        && (isClose(days, wanted) || Math.abs(days - wanted) <= ONE_SECOND);
  }

  public List<Step> replayed() {
    var steps = new ArrayList<Step>();
    for (var review : reviews) {
      var state = steps.isEmpty() ? null : steps.getLast().state();
      steps.add(Fsrs7.next(state, review.rating(), review.days()));
    }
    return steps;
  }

  public record ReferenceReview(double days, Rating rating, Step step) {

    private static ReferenceReview of(String[] row) {
      var state =
          new RecallState(
              Double.parseDouble(row[4]), Double.parseDouble(row[5]), Double.parseDouble(row[6]));
      return new ReferenceReview(
          Double.parseDouble(row[2]),
          Rating.values()[Integer.parseInt(row[3]) - 1],
          new Step(state, Double.parseDouble(row[7])));
    }
  }
}
