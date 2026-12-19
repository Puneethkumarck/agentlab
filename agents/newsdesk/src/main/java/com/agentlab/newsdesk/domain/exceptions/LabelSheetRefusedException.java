package com.agentlab.newsdesk.domain.exceptions;

import static java.util.stream.Collectors.joining;

import com.agentlab.newsdesk.domain.newsday.FeedGap;

import java.time.LocalDate;
import java.util.List;

public class LabelSheetRefusedException extends RuntimeException {

  private LabelSheetRefusedException(String message) {
    super(message);
  }

  public static LabelSheetRefusedException notCaptured(LocalDate date) {
    return new LabelSheetRefusedException("The news day %s was not captured".formatted(date));
  }

  public static LabelSheetRefusedException notComplete(LocalDate date, List<FeedGap> gaps) {
    return new LabelSheetRefusedException(
        "The news day %s is not complete: %s"
            .formatted(
                date,
                gaps.stream()
                    .map(gap -> "%s %s".formatted(gap.feed(), gap.reason()))
                    .collect(joining(", "))));
  }

  public static LabelSheetRefusedException alreadyLabelled(LocalDate date) {
    return new LabelSheetRefusedException(
        "The sheet of %s has labels and is never overwritten".formatted(date));
  }

  public static LabelSheetRefusedException firstNotLabelled(LocalDate date) {
    return new LabelSheetRefusedException(
        "A second sheet of %s needs a first one with labels".formatted(date));
  }

  public static LabelSheetRefusedException withProblems(List<String> problems) {
    return new LabelSheetRefusedException(String.join("\n", problems));
  }

  public static LabelSheetRefusedException noSheet(LocalDate date) {
    return new LabelSheetRefusedException(
        "There is no such sheet of %s; write it first".formatted(date));
  }
}
