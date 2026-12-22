package com.agentlab.coach.application.review;

import static com.agentlab.coach.test.fixtures.AnswerFixtures.question;
import static com.agentlab.coach.test.fixtures.CourseFixtures.kiteCourse;
import static com.agentlab.coach.test.fixtures.ReviewFixtures.review;
import static com.agentlab.coach.test.fixtures.SessionFixtures.ADA;
import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.agentlab.coach.domain.review.AnswerMarker;
import com.agentlab.coach.domain.review.AnswerResult;
import com.agentlab.coach.domain.review.Asking;
import com.agentlab.coach.domain.review.MarkedAnswer;
import com.agentlab.coach.domain.review.MarkingRun;
import com.agentlab.coach.domain.review.NextQuestion;
import com.agentlab.coach.domain.review.QuestionReviews;
import com.agentlab.coach.domain.review.Rating;
import com.agentlab.coach.domain.review.ReviewPlan;
import com.agentlab.coach.domain.review.ReviewRepository;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReviewHandlerTest {

  private static final String ANSWER = "The leaves.";
  private static final OpenedQuestion OPENED =
      new OpenedQuestion(question("wind-sign"), 1, UUID.randomUUID());

  @Mock private ReviewRepository reviews;
  @Mock private ReviewRecorder recorder;
  @Mock private AnswerMarker marker;
  private ReviewHandler handler;

  @BeforeEach
  void aWeekAfterMonday() {
    var clock = Clock.fixed(MONDAY.plus(Duration.ofDays(7)), ZoneOffset.UTC);
    handler = new ReviewHandler(kiteCourse(), reviews, recorder, marker, clock);
  }

  @Test
  void shouldGiveTheQuestionThatIsDue() {
    // given
    given(reviews.all(ADA)).willReturn(List.of(review("wind-sign", 1, Rating.GOOD, Duration.ZERO)));

    // when
    var next = handler.next(ADA);

    // then
    assertThat(next)
        .isEqualTo(new NextQuestion.Asked(new Asking("wind", question("wind-sign"), 2)));
  }

  @Test
  void shouldGiveTheProgressOfTheLearner() {
    // given
    var stored = List.of(review("wind-sign", 1, Rating.GOOD, Duration.ZERO));
    given(reviews.all(ADA)).willReturn(stored);

    // when
    var progress = handler.progress(ADA);

    // then
    assertThat(progress)
        .isEqualTo(new ReviewPlan(kiteCourse(), stored).progress(MONDAY.plus(Duration.ofDays(7))));
  }

  @Test
  void shouldGiveTheHint() {
    // given
    given(recorder.showHint(ADA, "wind-sign", 1)).willReturn("Look at a tree.");

    // when
    var hint = handler.hint(ADA, "wind-sign", 1);

    // then
    assertThat(hint).isEqualTo("Look at a tree.");
  }

  @Test
  void shouldRecordAnAnswerThatWasMarked() {
    // given
    var marked = new MarkingRun.Marked(RunId.random(), new MarkedAnswer(List.of(), List.of("L")));
    var reviewed =
        new AnswerResult.Reviewed(
            marked.runId(),
            marked.answer(),
            false,
            new QuestionReviews(List.of(review("wind-sign", 1, Rating.AGAIN, Duration.ZERO))));
    given(recorder.open(ADA, "wind-sign", 1)).willReturn(OPENED);
    given(marker.mark(question("wind-sign"), ANSWER)).willReturn(marked);
    given(recorder.record(ADA, OPENED, marked)).willReturn(reviewed);

    // when
    var result = handler.answer(ADA, "wind-sign", 1, ANSWER);

    // then
    assertThat(result).isEqualTo(reviewed);
  }

  @Test
  void shouldRecordNothingWhenTheRunStopped() {
    // given
    var runId = RunId.random();
    given(recorder.open(ADA, "wind-sign", 1)).willReturn(OPENED);
    given(marker.mark(question("wind-sign"), ANSWER))
        .willReturn(new MarkingRun.Stopped(runId, RunOutcome.TIMEOUT));

    // when
    var result = handler.answer(ADA, "wind-sign", 1, ANSWER);

    // then
    assertThat(result).isEqualTo(new AnswerResult.NotReviewed(runId, RunOutcome.TIMEOUT));
  }
}
