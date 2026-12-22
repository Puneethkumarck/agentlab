package com.agentlab.coach.application.review;

import static com.agentlab.coach.test.fixtures.AnswerFixtures.question;
import static com.agentlab.coach.test.fixtures.CourseFixtures.kiteCourse;
import static com.agentlab.coach.test.fixtures.ReviewFixtures.review;
import static com.agentlab.coach.test.fixtures.SessionFixtures.ADA;
import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.coach.domain.exceptions.QuestionAlreadyAnsweredException;
import com.agentlab.coach.domain.exceptions.QuestionNotAskedException;
import com.agentlab.coach.domain.review.AnswerResult;
import com.agentlab.coach.domain.review.MarkedAnswer;
import com.agentlab.coach.domain.review.MarkedAnswer.Made;
import com.agentlab.coach.domain.review.MarkingRun;
import com.agentlab.coach.domain.review.OpenAsking;
import com.agentlab.coach.domain.review.QuestionReviews;
import com.agentlab.coach.domain.review.Rating;
import com.agentlab.coach.domain.review.ReviewRepository;
import com.agentlab.platform.run.RunId;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReviewRecorderTest {

  private static final UUID ASKING_ID = UUID.randomUUID();
  private static final Duration A_WEEK = Duration.ofDays(7);
  private static final MarkingRun.Marked FULL =
      new MarkingRun.Marked(
          RunId.random(),
          new MarkedAnswer(List.of(new Made("Leaves move all the time", "leaves")), List.of()));

  @Mock private ReviewRepository reviews;
  private ReviewRecorder recorder;

  @BeforeEach
  void aWeekAfterMonday() {
    var clock = Clock.fixed(MONDAY.plus(A_WEEK), ZoneOffset.UTC);
    recorder = new ReviewRecorder(kiteCourse(), reviews, clock);
  }

  @Test
  void shouldOpenAnAsking() {
    // given
    given(reviews.allToAnswer(ADA)).willReturn(List.of());
    given(reviews.open(ADA, "wind-sign", 1)).willReturn(new OpenAsking(ASKING_ID, false));

    // when
    var opened = recorder.open(ADA, "wind-sign", 1);

    // then
    assertThat(opened).isEqualTo(new OpenedQuestion(question("wind-sign"), 1, ASKING_ID));
  }

  @Test
  void shouldRecordThatTheHintWasShown() {
    // given
    given(reviews.allToAnswer(ADA)).willReturn(List.of());

    // when
    var hint = recorder.showHint(ADA, "wind-sign", 1);

    // then
    assertThat(hint).isEqualTo("Look at a tree.");
    then(reviews).should().showHint(ADA, "wind-sign", 1);
  }

  @Test
  void shouldRecordNoHintForAQuestionThatIsNotAskedNow() {
    // given
    given(reviews.allToAnswer(ADA)).willReturn(List.of());

    // when
    var thrown = catchThrowable(() -> recorder.showHint(ADA, "launch-stand", 1));

    // then
    assertThat(thrown)
        .isInstanceOf(QuestionNotAskedException.class)
        .hasMessage("Asking 1 of the question launch-stand is not to be answered now");
    then(reviews).should().allToAnswer(ADA);
    then(reviews).shouldHaveNoMoreInteractions();
  }

  @Test
  void shouldStoreAReviewAndGiveTheReviewsOfItsQuestion() {
    // given
    var first = review("wind-sign", 1, Rating.GOOD, Duration.ZERO);
    var other = review("wind-steady", 1, Rating.GOOD, Duration.ZERO);
    var second = review("wind-sign", 2, Rating.HARD, A_WEEK);
    given(reviews.allToAnswer(ADA)).willReturn(List.of(first, other));
    given(reviews.opened(ADA, "wind-sign", 2))
        .willReturn(Optional.of(new OpenAsking(ASKING_ID, true)));
    given(reviews.add(second)).willReturn(true);

    // when
    var reviewed =
        recorder.record(ADA, new OpenedQuestion(question("wind-sign"), 2, ASKING_ID), FULL);

    // then
    assertThat(reviewed)
        .isEqualTo(
            new AnswerResult.Reviewed(
                FULL.runId(), FULL.answer(), true, new QuestionReviews(List.of(first, second))));
  }

  static Stream<Optional<OpenAsking>> otherAskings() {
    return Stream.of(Optional.empty(), Optional.of(new OpenAsking(UUID.randomUUID(), true)));
  }

  @ParameterizedTest
  @MethodSource("otherAskings")
  void shouldRefuseAnAnswerWhoseAskingIsGoneOrMadeAnew(Optional<OpenAsking> stored) {
    // given
    given(reviews.allToAnswer(ADA)).willReturn(List.of());
    given(reviews.opened(ADA, "wind-sign", 1)).willReturn(stored);

    // when / then
    assertThatThrownBy(() ->
            recorder.record(ADA, new OpenedQuestion(question("wind-sign"), 1, ASKING_ID), FULL))
        .isInstanceOf(QuestionNotAskedException.class)
        .hasMessage("Asking 1 of the question wind-sign is not to be answered now");
  }

  @Test
  void shouldRefuseTheSecondOfTwoAnswersAtOnce() {
    // given
    given(reviews.allToAnswer(ADA)).willReturn(List.of());
    given(reviews.opened(ADA, "wind-sign", 1))
        .willReturn(Optional.of(new OpenAsking(ASKING_ID, false)));
    given(reviews.add(review("wind-sign", 1, Rating.GOOD, A_WEEK))).willReturn(false);

    // when / then
    assertThatThrownBy(() ->
            recorder.record(ADA, new OpenedQuestion(question("wind-sign"), 1, ASKING_ID), FULL))
        .isInstanceOf(QuestionAlreadyAnsweredException.class)
        .hasMessage("Asking 1 of the question wind-sign has its answer already");
  }
}
