package com.agentlab.coach.test.fixtures;

import static com.agentlab.coach.test.fixtures.SessionFixtures.ADA;
import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.coach.domain.mastery.ConceptProgress;
import com.agentlab.coach.domain.mastery.ConceptState;
import com.agentlab.coach.domain.review.Rating;
import com.agentlab.coach.domain.review.Review;

import lombok.NoArgsConstructor;

import java.time.Duration;
import java.util.List;

@NoArgsConstructor(access = PRIVATE)
public final class ReviewFixtures {

  public static ConceptProgress progress(String concept, double mastery, String... waitsFor) {
    return ConceptProgress.builder()
        .concept(CourseFixtures.concept(concept))
        .mastery(mastery)
        .state(waitsFor.length == 0 ? ConceptState.READY : ConceptState.WAITING)
        .waitsFor(List.of(waitsFor))
        .dueQuestions(1)
        .build();
  }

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
