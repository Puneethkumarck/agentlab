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

public record ReferenceCard(int number, List<ReferenceReview> reviews) {

  private static final String FILE = "fsrs7-reference.csv";

  public static Stream<ReferenceCard> all() {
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
              .map(card -> new ReferenceCard(card.getKey(), card.getValue()));
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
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
