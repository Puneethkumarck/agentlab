package com.agentlab.coach.application.review;

import com.agentlab.coach.domain.course.Course;
import com.agentlab.coach.domain.mastery.Progress;
import com.agentlab.coach.domain.review.AnswerMarker;
import com.agentlab.coach.domain.review.AnswerResult;
import com.agentlab.coach.domain.review.MarkingRun;
import com.agentlab.coach.domain.review.NextQuestion;
import com.agentlab.coach.domain.review.ReviewPlan;
import com.agentlab.coach.domain.review.ReviewRepository;
import com.agentlab.coach.domain.session.Learner;

import lombok.RequiredArgsConstructor;

import java.time.Clock;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ReviewHandler {

  private final Course course;
  private final ReviewRepository reviews;
  private final ReviewRecorder recorder;
  private final AnswerMarker marker;
  private final Clock clock;

  public NextQuestion next(Learner learner) {
    return new ReviewPlan(course, reviews.all(learner)).next(clock.instant());
  }

  public Progress progress(Learner learner) {
    return new ReviewPlan(course, reviews.all(learner)).progress(clock.instant());
  }

  public String hint(Learner learner, String question, int asking) {
    return recorder.showHint(learner, question, asking);
  }

  public AnswerResult answer(Learner learner, String question, int asking, String answer) {
    var opened = recorder.open(learner, question, asking);
    return switch (marker.mark(opened.question(), answer)) {
      case MarkingRun.Marked marked -> recorder.record(learner, opened, marked);
      case MarkingRun.Stopped(var runId, var outcome) ->
          new AnswerResult.NotReviewed(runId, outcome);
    };
  }
}
