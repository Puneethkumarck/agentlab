package com.agentlab.coach.test.fixtures;

import static com.agentlab.coach.test.fixtures.SessionFixtures.ADA;
import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.coach.domain.review.Rating;
import com.agentlab.coach.domain.review.Review;

import lombok.NoArgsConstructor;

import java.time.Duration;

@NoArgsConstructor(access = PRIVATE)
public final class ReviewFixtures {

  public static Review review(String question, int number, Rating rating, Duration afterMonday) {
    return Review.builder()
        .learner(ADA)
        .question(question)
        .number(number)
        .rating(rating)
        .at(MONDAY.plus(afterMonday))
        .build();
  }
}
