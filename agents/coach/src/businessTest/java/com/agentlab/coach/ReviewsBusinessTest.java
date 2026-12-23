package com.agentlab.coach;

import static com.agentlab.coach.test.fixtures.AnswerFixtures.made;
import static com.agentlab.coach.test.fixtures.AnswerFixtures.marked;
import static com.agentlab.coach.test.fixtures.ApiErrorFixtures.apiError;
import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.agentlab.coach.api.model.AnswerQuestionRequest;
import com.agentlab.coach.api.model.ApiError;
import com.agentlab.coach.api.model.NextQuestionResponse;
import com.agentlab.coach.api.model.NextQuestionResponse.AskedQuestionResponse;
import com.agentlab.coach.api.model.ReviewResponse;
import com.agentlab.coach.test.config.MovableClockConfiguration;
import com.agentlab.platform.test.clock.MovableClock;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@Import(MovableClockConfiguration.class)
class ReviewsBusinessTest extends BusinessTest {

  private static final AskedQuestionResponse SIGN =
      new AskedQuestionResponse(
          "wind-sign", "wind", "How do you see that the wind is right for a kite?", 1);

  @Autowired private MovableClock clock;

  ReviewsBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @BeforeEach
  void backToMonday() {
    clock.reset();
  }

  @Test
  void shouldAskTheFirstQuestionWithoutItsHintOrKeyPoints() {
    // when
    var body = body("/v1/learners/" + learner + "/questions/next");

    // then
    assertThat(body).contains(SIGN.text()).doesNotContain("Look at a tree", "Leaves move");
    assertThat(coach.nextQuestion(learner)).isEqualTo(new NextQuestionResponse(SIGN, null));
  }

  @Test
  void shouldAskEveryNewQuestionAndThenSayWhenTheNextOneIsDue() {
    // given
    review("wind-sign", 1, 1);
    var steady = review("wind-steady", 1, 2);
    var beforeTheLast = coach.nextQuestion(learner);
    review("launch-stand", 1, 1);

    // when
    var next = coach.nextQuestion(learner);

    // then
    assertThat(beforeTheLast.question().id()).isEqualTo("launch-stand");
    assertThat(next).isEqualTo(new NextQuestionResponse(null, steady.dueAt()));
  }

  @Test
  void shouldAskLessOftenOverTheWeeksAndSoonAgainWhatWasForgotten() {
    // given
    var last = review("wind-sign", 1, 1);
    review("wind-steady", 1, 2);
    review("launch-stand", 1, 1);
    var waits = new ArrayList<Duration>();
    for (var asking = 2; asking <= 4; asking++) {
      waits.add(Duration.between(last.reviewedAt(), last.dueAt()));
      clock.advance(waits.getLast());
      last = review("wind-sign", asking, 1);
    }
    var remembered = Duration.between(last.reviewedAt(), last.dueAt());
    clock.advance(remembered);

    // when
    var forgotten = review("wind-sign", 5, 0);

    // then
    assertThat(waits.getFirst()).isBetween(Duration.ofDays(4), Duration.ofDays(5));
    assertThat(waits).isSorted();
    assertThat(remembered).isBetween(waits.getLast(), Duration.ofDays(365));
    assertThat(clock.instant()).isAfter(MONDAY.plus(Duration.ofDays(21)));
    assertThat(Duration.between(forgotten.reviewedAt(), forgotten.dueAt()))
        .isBetween(Duration.ofMinutes(10), waits.getFirst());
  }

  @Test
  void shouldAskTheForgottenQuestionAgainWithItsNextNumber() {
    // given
    var forgotten = review("wind-sign", 1, 0);
    clock.advance(Duration.ofMinutes(10));

    // when
    var next = coach.nextQuestion(learner);

    // then
    assertThat(forgotten)
        .isEqualTo(
            ReviewResponse.builder()
                .question("wind-sign")
                .asking(1)
                .rating("AGAIN")
                .made(List.of())
                .missed(List.of("Leaves move all the time"))
                .reviewedAt(MONDAY)
                .dueAt(MONDAY.plus(Duration.ofMinutes(10)))
                .build());
    assertThat(next)
        .isEqualTo(
            new NextQuestionResponse(
                new AskedQuestionResponse("wind-sign", "wind", SIGN.text(), 2), null));
  }

  @Test
  void shouldStoreOneOfTwoAnswersToOneAsking() throws InterruptedException {
    // given
    var request = new AnswerQuestionRequest(1, "Leaves move all the time");
    var mark = marked(made(1, "Leaves move all the time"));
    anthropic.stubConversation(mark, mark);
    Callable<ResponseEntity<ApiError>> answer =
        () -> coach.refusedAnswer(learner, "wind-sign", request);
    try (var requests = Executors.newVirtualThreadPerTaskExecutor()) {
      // when
      var answered = requests.invokeAll(Stream.generate(() -> answer).limit(2).toList());

      // then
      assertThat(answered)
          .extracting(Future::resultNow)
          .extracting(ResponseEntity::getStatusCode, reply -> reply.getBody().code())
          .containsExactlyInAnyOrder(
              tuple(HttpStatus.OK, null), tuple(HttpStatus.CONFLICT, "AGL-COA-0208"));
    }
  }

  @Test
  void shouldRefuseTheNextAskingBeforeItIsDue() {
    // given
    review("wind-sign", 1, 1);

    // when
    var refused = coach.refusedAnswer(learner, "wind-sign", new AnswerQuestionRequest(2, "Leaves"));

    // then
    assertThat(refused.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(refused.getBody())
        .isEqualTo(
            apiError(
                "AGL-COA-0209",
                "Conflict",
                "Asking 2 of the question wind-sign is not to be answered now",
                null));
    assertThat(anthropic.messageRequests()).hasSize(1);
  }

  @Test
  void shouldRefuseAnAnswerToAnUnknownQuestion() {
    // when
    var refused =
        coach.refusedAnswer(
            learner, "sailing", new AnswerQuestionRequest(1, "Leaves move all the time"));

    // then
    assertThat(refused.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    assertThat(refused.getBody())
        .isEqualTo(
            apiError("AGL-COA-0207", "Not Found", "The course has no question sailing", null));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{\"asking\": 1}",
        "{\"asking\": 1, \"rating\": \"GOOD\"}",
        "{\"asking\": 1, \"answer\": \" \"}",
        "{\"asking\": 0, \"answer\": \"Leaves\"}",
        "{\"asking\": 1, \"answer\": \"a\\u0000b\"}",
        "{\"asking\": 1.9, \"answer\": \"Leaves\"}"
      })
  void shouldRefuseARequestWithoutAnAnswerInWords(String request) {
    // when
    var refused = coach.refusedAnswer(learner, "wind-sign", request);

    // then
    assertThat(refused.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(refused.getBody().code()).isEqualTo("AGL-COA-0003");
    assertThat(coach.nextQuestion(learner)).isEqualTo(new NextQuestionResponse(SIGN, null));
  }

  @Test
  void shouldRefuseAnAnswerThatIsTooLong() {
    // given
    var request = new AnswerQuestionRequest(1, "a".repeat(2_001));

    // when
    var refused = coach.refusedAnswer(learner, "wind-sign", request);

    // then
    assertThat(refused.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(refused.getBody().details().errors()).containsOnlyKeys("answer");
  }

  @Test
  void shouldForgetTheReviewsOfADeletedLearner() {
    // given
    review("wind-sign", 1, 1);

    // when
    coach.delete("/v1/learners/" + learner);

    // then
    assertThat(coach.nextQuestion(learner)).isEqualTo(new NextQuestionResponse(SIGN, null));
  }
}
