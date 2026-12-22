package com.agentlab.coach.application.review;

import com.agentlab.coach.domain.course.Course;
import com.agentlab.coach.domain.exceptions.QuestionAlreadyAnsweredException;
import com.agentlab.coach.domain.review.NextQuestion;
import com.agentlab.coach.domain.review.QuestionReviews;
import com.agentlab.coach.domain.review.Rating;
import com.agentlab.coach.domain.review.Review;
import com.agentlab.coach.domain.review.ReviewPlan;
import com.agentlab.coach.domain.review.ReviewRepository;
import com.agentlab.coach.domain.session.Learner;

import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReviewHandler {

  private final Course course;
  private final ReviewRepository reviews;
  private final Clock clock;

  public NextQuestion next(Learner learner) {
    return new ReviewPlan(course, reviews.all(learner)).next(now());
  }

  @Transactional
  public QuestionReviews answer(Learner learner, String question, int asking, Rating rating) {
    var earlier = reviews.allToAnswer(learner);
    var review = new Review(learner, question, asking, rating, now());
    new ReviewPlan(course, earlier).requireAsked(question, asking, review.at());
    if (!reviews.add(review)) {
      throw QuestionAlreadyAnsweredException.of(question, asking);
    }
    return new QuestionReviews(
        Stream.concat(
                earlier.stream().filter(former -> former.question().equals(question)),
                Stream.of(review))
            .toList());
  }

  private Instant now() {
    return clock.instant().truncatedTo(ChronoUnit.MICROS);
  }
}
