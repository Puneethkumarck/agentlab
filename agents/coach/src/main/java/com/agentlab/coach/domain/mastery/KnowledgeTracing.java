package com.agentlab.coach.domain.mastery;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.coach.domain.review.Rating;

import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor(access = PRIVATE)
public final class KnowledgeTracing {

  private static final double KNOWN_BEFORE = 0.2;
  private static final double LEARNED = 0.15;
  private static final double SLIP = 0.1;
  private static final double GUESS = 0.1;

  public static double mastery(List<Rating> ratings) {
    return afterEach(ratings).getLast();
  }

  static List<Double> afterEach(List<Rating> ratings) {
    var known = new ArrayList<>(List.of(KNOWN_BEFORE));
    for (var rating : ratings) {
      var shown = afterSeeing(known.getLast(), rating == Rating.GOOD);
      known.add(shown + (1 - shown) * LEARNED);
    }
    return List.copyOf(known);
  }

  private static double afterSeeing(double known, boolean right) {
    var ifKnown = known * (right ? 1 - SLIP : SLIP);
    var ifNotKnown = (1 - known) * (right ? GUESS : 1 - GUESS);
    return ifKnown / (ifKnown + ifNotKnown);
  }
}
