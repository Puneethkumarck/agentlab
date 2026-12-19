package com.agentlab.newsdesk.test.eval;

import com.agentlab.newsdesk.domain.digest.Category;
import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.Grader;

import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@RequiredArgsConstructor
public final class CategoryGrader implements Grader {

  public static final String ACCURACY = "category-accuracy";

  private final Map<String, LabelledDay> days;

  @Override
  public Optional<String> failure(EvalCase evalCase, CaseRun run) {
    return Optional.empty();
  }

  @Override
  public Map<String, Double> metrics(EvalCase evalCase, CaseRun run) {
    var answer = run.answer();
    if (answer == null) {
      return Map.of();
    }
    var day = Objects.requireNonNull(days.get(evalCase.question()));
    var digest = DigestAnswer.parse(answer);
    var graded =
        digest.citedItems().stream()
            .filter(number -> day.label(number).category() != null)
            .toList();
    if (graded.isEmpty()) {
      return Map.of();
    }
    var right =
        graded.stream()
            .filter(number -> carries(digest, number, day.label(number).category()))
            .count();
    return Map.of(ACCURACY, (double) right / graded.size());
  }

  private static boolean carries(DigestAnswer digest, int number, Category category) {
    return digest.stories().stream()
        .filter(story -> story.citations().contains(number))
        .anyMatch(story -> story.category().equals(category.name()));
  }
}
