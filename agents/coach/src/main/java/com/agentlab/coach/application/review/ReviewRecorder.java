package com.agentlab.coach.application.review;

import com.agentlab.coach.domain.course.Course;
import com.agentlab.coach.domain.course.Question;
import com.agentlab.coach.domain.exceptions.QuestionAlreadyAnsweredException;
import com.agentlab.coach.domain.exceptions.QuestionNotAskedException;
import com.agentlab.coach.domain.review.AnswerResult;
import com.agentlab.coach.domain.review.MarkingRun;
import com.agentlab.coach.domain.review.QuestionReviews;
import com.agentlab.coach.domain.review.Review;
import com.agentlab.coach.domain.review.ReviewPlan;
import com.agentlab.coach.domain.review.ReviewRepository;
import com.agentlab.coach.domain.session.Learner;

import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class ReviewRecorder {

  private final Course course;
  private final ReviewRepository reviews;
  private final Clock clock;

  @Transactional
  public OpenedQuestion open(Learner learner, String question, int asking) {
    var asked = requireAsked(learner, question, asking);
    return new OpenedQuestion(asked, asking, reviews.open(learner, question, asking).id());
  }

  @Transactional
  public String showHint(Learner learner, String question, int asking) {
    var asked = requireAsked(learner, question, asking);
    reviews.showHint(learner, question, asking);
    return asked.hint();
  }

  @Transactional
  public AnswerResult.Reviewed record(
      Learner learner, OpenedQuestion answered, MarkingRun.Marked marked) {
    var question = answered.question().id();
    var asking = answered.asking();
    var earlier = reviews.allToAnswer(learner);
    var now = now();
    new ReviewPlan(course, earlier).requireAsked(question, asking, now);
    var opened =
        reviews
            .opened(learner, question, asking)
            .filter(open -> open.id().equals(answered.askingId()))
            .orElseThrow(() -> QuestionNotAskedException.of(question, asking));
    var rating = marked.answer().rating(opened.hintShown());
    var review = new Review(learner, question, asking, rating, now);
    if (!reviews.add(review)) {
      throw QuestionAlreadyAnsweredException.of(question, asking);
    }
    var ofTheQuestion =
        Stream.concat(
                earlier.stream().filter(former -> former.question().equals(question)),
                Stream.of(review))
            .toList();
    return new AnswerResult.Reviewed(
        marked.runId(), marked.answer(), opened.hintShown(), new QuestionReviews(ofTheQuestion));
  }

  private Question requireAsked(Learner learner, String question, int asking) {
    return new ReviewPlan(course, reviews.allToAnswer(learner))
        .requireAsked(question, asking, now());
  }

  private Instant now() {
    return clock.instant().truncatedTo(ChronoUnit.MICROS);
  }
}
