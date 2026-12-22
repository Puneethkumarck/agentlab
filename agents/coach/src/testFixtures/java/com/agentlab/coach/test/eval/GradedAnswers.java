package com.agentlab.coach.test.eval;

import static java.util.Objects.requireNonNullElse;

import com.agentlab.coach.domain.course.Course;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

public record GradedAnswers(@Nullable List<GradedAnswer> answers) {

  public GradedAnswers {
    answers = requireNonNullElse(answers, List.of());
  }

  public record GradedAnswer(
      @Nullable String question, @Nullable String text, @Nullable List<String> makes) {}

  public static GradedAnswers load(Path file) {
    return EvalFiles.read(file, GradedAnswers.class);
  }

  public Stream<String> texts() {
    return answers.stream().map(GradedAnswer::text);
  }

  public List<String> problemsWith(Course course) {
    var questions = new HashSet<String>();
    return answers.stream()
        .flatMap(answer ->
            Stream.concat(
                questions.add(answer.question())
                    ? Stream.empty()
                    : Stream.of("there are two answers to " + answer.question()),
                problems(answer, course)))
        .toList();
  }

  public List<GradedAnswer> partlyRight(Course course) {
    return answers.stream()
        .filter(answer -> answer.makes() != null && !answer.makes().isEmpty())
        .filter(answer ->
            EvalFiles.question(course, answer.question())
                .filter(question -> question.keyPoints().size() > answer.makes().size())
                .isPresent())
        .toList();
  }

  private static Stream<String> problems(GradedAnswer answer, Course course) {
    var makes = answer.makes();
    if (answer.text() == null || makes == null) {
      return Stream.of("an answer to %s has no text or no makes".formatted(answer.question()));
    }
    return EvalFiles.question(course, answer.question())
        .map(question -> EvalFiles.foreignKeyPoints(question, makes).stream())
        .orElseGet(() -> Stream.of("the course has no question " + answer.question()));
  }
}
