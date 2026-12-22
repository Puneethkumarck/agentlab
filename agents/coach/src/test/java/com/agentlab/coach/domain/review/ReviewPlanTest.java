package com.agentlab.coach.domain.review;

import static com.agentlab.coach.test.fixtures.CourseFixtures.concept;
import static com.agentlab.coach.test.fixtures.CourseFixtures.kiteCourse;
import static com.agentlab.coach.test.fixtures.CourseFixtures.question;
import static com.agentlab.coach.test.fixtures.ReviewFixtures.review;
import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.coach.domain.course.Course;
import com.agentlab.coach.domain.course.Question;
import com.agentlab.coach.domain.exceptions.QuestionAlreadyAnsweredException;
import com.agentlab.coach.domain.exceptions.QuestionNotAskedException;
import com.agentlab.coach.domain.exceptions.QuestionNotFoundException;
import com.agentlab.coach.domain.mastery.ConceptProgress;
import com.agentlab.coach.domain.mastery.ConceptState;
import com.agentlab.coach.domain.mastery.KnowledgeTracing;
import com.agentlab.coach.domain.mastery.Progress;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ReviewPlanTest {

  private static final Course COURSE = kiteCourse();
  private static final Question SIGN = COURSE.concept("wind").questions().getFirst();
  private static final Question STEADY = COURSE.concept("wind").questions().getLast();
  private static final Question STAND = COURSE.concept("launch").questions().getFirst();
  private static final Review SIGN_GOOD = review("wind-sign", 1, Rating.GOOD, Duration.ZERO);
  private static final Review STEADY_GOOD =
      review("wind-steady", 1, Rating.GOOD, Duration.ofMinutes(1));
  private static final Review STEADY_AGAIN =
      review("wind-steady", 1, Rating.AGAIN, Duration.ofMinutes(1));
  private static final Review STAND_GOOD =
      review("launch-stand", 1, Rating.GOOD, Duration.ofMinutes(2));

  @Test
  void shouldStartWithTheFirstConceptThatNeedsNothing() {
    // given
    var concepts = COURSE.concepts();
    var reversed = new Course("Flying a kite", concepts.reversed());

    // when
    var next = new ReviewPlan(reversed, List.of()).next(MONDAY);

    // then
    assertThat(next).isEqualTo(new NextQuestion.Asked(new Asking("wind", SIGN, 1)));
  }

  @Test
  void shouldAskAConceptWhenWhatItNeedsIsMastered() {
    // given
    var plan = new ReviewPlan(COURSE, List.of(SIGN_GOOD, STEADY_GOOD));

    // when
    var next = plan.next(MONDAY.plus(Duration.ofMinutes(2)));

    // then
    assertThat(next).isEqualTo(new NextQuestion.Asked(new Asking("launch", STAND, 1)));
  }

  @Test
  void shouldAskNothingNewWhileWhatItNeedsIsNotMastered() {
    // given
    var plan = new ReviewPlan(COURSE, List.of(SIGN_GOOD, STEADY_AGAIN));

    // when
    var next = plan.next(MONDAY.plus(Duration.ofMinutes(2)));

    // then
    assertThat(next).isEqualTo(new NextQuestion.NothingDue(MONDAY.plus(Duration.ofMinutes(11))));
  }

  @Test
  void shouldAskADueQuestionBeforeANewOne() {
    // given
    var signAgain = SIGN_GOOD.toBuilder().rating(Rating.AGAIN).build();
    var plan = new ReviewPlan(COURSE, List.of(signAgain));

    // when
    var next = plan.next(MONDAY.plus(Duration.ofMinutes(10)));

    // then
    assertThat(next).isEqualTo(new NextQuestion.Asked(new Asking("wind", SIGN, 2)));
  }

  @Test
  void shouldAskTheQuestionThatHasBeenDueLongest() {
    // given
    var signAgain = SIGN_GOOD.toBuilder().rating(Rating.AGAIN).at(MONDAY.plusSeconds(90)).build();
    var plan = new ReviewPlan(COURSE, List.of(signAgain, STEADY_AGAIN, STAND_GOOD));

    // when
    var next = plan.next(MONDAY.plus(Duration.ofDays(1)));

    // then
    assertThat(next).isEqualTo(new NextQuestion.Asked(new Asking("wind", STEADY, 2)));
  }

  @Test
  void shouldSayWhenTheNextQuestionIsDue() {
    // given
    var plan = new ReviewPlan(COURSE, List.of(SIGN_GOOD, STEADY_AGAIN, STAND_GOOD));

    // when
    var next = plan.next(MONDAY.plus(Duration.ofMinutes(3)));

    // then
    assertThat(next).isEqualTo(new NextQuestion.NothingDue(MONDAY.plus(Duration.ofMinutes(11))));
  }

  @Test
  void shouldIgnoreReviewsOfAQuestionThatTheCourseNoLongerHas() {
    // given
    var gone = review("sailing", 1, Rating.AGAIN, Duration.ZERO);

    // when
    var next = new ReviewPlan(COURSE, List.of(gone)).next(MONDAY.plus(Duration.ofDays(1)));

    // then
    assertThat(next).isEqualTo(new NextQuestion.Asked(new Asking("wind", SIGN, 1)));
  }

  @ParameterizedTest
  @CsvSource({"wind-sign, 2", "wind-steady, 2", "launch-stand, 2"})
  void shouldRefuseAnAnswerToWhatIsNotAskedNow(String question, int asking) {
    // given
    var plan = new ReviewPlan(COURSE, List.of(SIGN_GOOD));

    // when / then
    assertThatThrownBy(() -> plan.requireAsked(question, asking, MONDAY.plusSeconds(60)))
        .isInstanceOf(QuestionNotAskedException.class)
        .hasMessage("Asking %d of the question %s is not to be answered now", asking, question);
  }

  @Test
  void shouldRefuseASecondAnswerToOneAsking() {
    // given
    var plan = new ReviewPlan(COURSE, List.of(SIGN_GOOD));

    // when / then
    assertThatThrownBy(() -> plan.requireAsked("wind-sign", 1, MONDAY.plusSeconds(60)))
        .isInstanceOf(QuestionAlreadyAnsweredException.class)
        .hasMessage("Asking 1 of the question wind-sign has its answer already");
  }

  @Test
  void shouldRefuseAnAnswerToAQuestionWhoseConceptIsNotOpen() {
    // given
    var plan = new ReviewPlan(COURSE, List.of());

    // when / then
    assertThatThrownBy(() -> plan.requireAsked("launch-stand", 1, MONDAY))
        .isInstanceOf(QuestionNotAskedException.class)
        .hasMessage("Asking 1 of the question launch-stand is not to be answered now");
  }

  @Test
  void shouldTakeAnAnswerToADueQuestion() {
    // given
    var plan = new ReviewPlan(COURSE, List.of(SIGN_GOOD, STEADY_AGAIN));

    // when / then
    assertThatCode(() -> plan.requireAsked("wind-steady", 2, MONDAY.plusSeconds(660)))
        .doesNotThrowAnyException();
  }

  @Test
  void shouldSayThatTheCourseHasNoSuchQuestion() {
    // given
    var plan = new ReviewPlan(COURSE, List.of());

    // when / then
    assertThatThrownBy(() -> plan.requireAsked("sailing", 1, MONDAY))
        .isInstanceOf(QuestionNotFoundException.class)
        .hasMessage("The course has no question sailing");
  }

  @Test
  void shouldTakeAnAnswerToANewQuestionOfAMasteredConcept() {
    // given
    var signGoodAgain = review("wind-sign", 2, Rating.GOOD, Duration.ofDays(5));
    var plan = new ReviewPlan(COURSE, List.of(SIGN_GOOD, signGoodAgain));

    // when
    var asked = plan.requireAsked("wind-steady", 1, MONDAY.plus(Duration.ofDays(5)));

    // then
    assertThat(asked).isEqualTo(STEADY);
  }

  @Test
  void shouldShowTheProgressOfEveryConcept() {
    // given
    var plan = new ReviewPlan(COURSE, List.of(SIGN_GOOD, STEADY_AGAIN));

    // when
    var progress = plan.progress(MONDAY.plus(Duration.ofMinutes(11)));

    // then
    assertThat(progress)
        .isEqualTo(
            new Progress(
                List.of(
                    ConceptProgress.builder()
                        .concept(COURSE.concept("wind"))
                        .mastery(KnowledgeTracing.mastery(List.of(Rating.GOOD, Rating.AGAIN)))
                        .state(ConceptState.READY)
                        .waitsFor(List.of())
                        .dueQuestions(1)
                        .build(),
                    ConceptProgress.builder()
                        .concept(COURSE.concept("launch"))
                        .mastery(0.2)
                        .state(ConceptState.WAITING)
                        .waitsFor(List.of("wind"))
                        .dueQuestions(0)
                        .build())));
    assertThat(progress.dueQuestions()).isEqualTo(1);
  }

  @Test
  void shouldTakeAnAnswerToANewQuestionWhosePrerequisiteWasForgottenMeanwhile() {
    // given
    var forgotten = review("wind-sign", 2, Rating.AGAIN, Duration.ofDays(5));
    var plan = new ReviewPlan(COURSE, List.of(SIGN_GOOD, STEADY_GOOD, forgotten));

    // when
    var asked = plan.requireAsked("launch-stand", 1, MONDAY.plus(Duration.ofDays(5)));

    // then
    assertThat(asked).isEqualTo(STAND);
  }

  @Test
  void shouldAskTheReadyConceptWithTheFewestOpenPrerequisites() {
    // given
    var course =
        new Course(
            "A course",
            List.of(
                concept("base"),
                concept("middle", "base"),
                concept("top", "middle"),
                concept("other")));
    var reviews =
        List.of(
            review("base-q", 1, Rating.AGAIN, Duration.ofDays(19)),
            review("middle-q", 1, Rating.GOOD, Duration.ofDays(6)),
            review("middle-q", 2, Rating.GOOD, Duration.ofDays(19)));

    // when
    var next = new ReviewPlan(course, reviews).next(MONDAY.plus(Duration.ofDays(19)));

    // then
    assertThat(next).isEqualTo(new NextQuestion.Asked(new Asking("other", question("other-q"), 1)));
  }
}
