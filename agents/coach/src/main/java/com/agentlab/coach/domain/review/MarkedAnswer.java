package com.agentlab.coach.domain.review;

import com.agentlab.coach.domain.course.Question;
import com.agentlab.coach.domain.text.Wording;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

public record MarkedAnswer(List<Made> made, List<String> missed) {

  public MarkedAnswer {
    made = List.copyOf(made);
    missed = List.copyOf(missed);
  }

  public static List<String> problems(Question question, String answer, List<KeyPointMark> marks) {
    var keyPoints = question.keyPoints().size();
    var numbers = marks.stream().map(KeyPointMark::keyPoint).sorted().toList();
    if (!numbers.equals(IntStream.rangeClosed(1, keyPoints).boxed().toList())) {
      return List.of("give exactly one mark for each key point from 1 to " + keyPoints);
    }
    return marks.stream()
        .filter(KeyPointMark::made)
        .filter(mark -> Wording.passage(answer, mark.words()).isEmpty())
        .map(mark ->
            "the words for key point %d are not in the answer; copy them from it, or say that the key point is not made"
                .formatted(mark.keyPoint()))
        .toList();
  }

  public static MarkedAnswer of(Question question, String answer, List<KeyPointMark> marks) {
    var inOrder = marks.stream().sorted(Comparator.comparingInt(KeyPointMark::keyPoint)).toList();
    return new MarkedAnswer(
        inOrder.stream()
            .filter(KeyPointMark::made)
            .map(mark ->
                new Made(
                    keyPoint(question, mark), Wording.passage(answer, mark.words()).orElseThrow()))
            .toList(),
        inOrder.stream()
            .filter(mark -> !mark.made())
            .map(mark -> keyPoint(question, mark))
            .toList());
  }

  public Rating rating(boolean withHint) {
    if (missed.isEmpty()) {
      return withHint ? Rating.HARD : Rating.GOOD;
    }
    return missed.size() == 1 && !made.isEmpty() ? Rating.HARD : Rating.AGAIN;
  }

  private static String keyPoint(Question question, KeyPointMark mark) {
    return question.keyPoints().get(mark.keyPoint() - 1);
  }

  public record Made(String keyPoint, String words) {}
}
