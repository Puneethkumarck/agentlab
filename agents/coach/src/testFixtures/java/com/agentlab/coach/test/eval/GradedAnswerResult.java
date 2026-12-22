package com.agentlab.coach.test.eval;

import com.agentlab.coach.test.eval.Expectation.Rating;
import com.agentlab.coach.test.eval.GradedAnswers.GradedAnswer;
import com.agentlab.platform.run.RunOutcome;

import java.util.List;
import java.util.Objects;

public record GradedAnswerResult(GradedAnswer answer, PlayedAnswer played) {

  public static GradedAnswerResult of(GradedAnswer answer, PlayedAnswer played) {
    if (!played.text().equals(answer.text())) {
      throw new IllegalArgumentException(
          "The answer to %s was marked with other words".formatted(answer.question()));
    }
    return new GradedAnswerResult(answer, played);
  }

  public boolean isMarked() {
    return played.outcome() == RunOutcome.ANSWERED;
  }

  public int keyPoints() {
    return played.keyPoints().size();
  }

  public long asTicked() {
    return played.keyPoints().stream()
        .filter(keyPoint -> ticked().contains(keyPoint) == played.made().contains(keyPoint))
        .count();
  }

  public Rating rating() {
    return Rating.of(played.made().size(), keyPoints(), false);
  }

  public Rating tickedRating() {
    return Rating.of(ticked().size(), keyPoints(), false);
  }

  public boolean isRatedTooWell() {
    return isMarked() && rating().compareTo(tickedRating()) > 0;
  }

  private List<String> ticked() {
    return Objects.requireNonNull(answer.makes());
  }
}
