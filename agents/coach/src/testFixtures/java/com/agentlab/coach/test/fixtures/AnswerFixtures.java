package com.agentlab.coach.test.fixtures;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.coach.api.model.AnswerResponse;
import com.agentlab.coach.api.model.ReviewResponse;
import com.agentlab.coach.api.model.ReviewResponse.MadeResponse;
import com.agentlab.coach.domain.course.Question;
import com.agentlab.coach.domain.review.KeyPointMark;
import com.agentlab.platform.run.RunOutcome;

import lombok.NoArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

@NoArgsConstructor(access = PRIVATE)
public final class AnswerFixtures {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  public static KeyPointMark made(int keyPoint, String words) {
    return new KeyPointMark(keyPoint, true, words);
  }

  public static KeyPointMark missed(int keyPoint) {
    return new KeyPointMark(keyPoint, false, "");
  }

  public static String marked(KeyPointMark... marks) {
    return endTurn(JSON.writeValueAsString(Map.of("marks", List.of(marks))));
  }

  public static Question question(String id) {
    return CourseFixtures.kiteCourse().concepts().stream()
        .flatMap(concept -> concept.questions().stream())
        .filter(question -> question.id().equals(id))
        .findFirst()
        .orElseThrow();
  }

  public static String fullAnswer(Question question) {
    return String.join(". ", question.keyPoints());
  }

  public static String markedAsMaking(Question question, int keyPoints) {
    return marked(
        IntStream.rangeClosed(1, question.keyPoints().size())
            .mapToObj(number ->
                number <= keyPoints
                    ? made(number, question.keyPoints().get(number - 1))
                    : missed(number))
            .toArray(KeyPointMark[]::new));
  }

  public static ReviewResponse rated(
      ReviewResponse read,
      String rating,
      boolean withHint,
      List<MadeResponse> made,
      String... missed) {
    return read.toBuilder()
        .rating(rating)
        .withHint(withHint)
        .made(made)
        .missed(List.of(missed))
        .build();
  }

  public static AnswerResponse notReviewed(UUID runId, RunOutcome outcome, String code) {
    return AnswerResponse.builder().outcome(outcome).errorCode(code).runId(runId).build();
  }
}
