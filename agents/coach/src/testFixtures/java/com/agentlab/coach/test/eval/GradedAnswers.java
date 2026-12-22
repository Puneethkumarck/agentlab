package com.agentlab.coach.test.eval;

import com.agentlab.coach.domain.course.Course;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

public record GradedAnswers(List<GradedAnswer> answers) {

  public GradedAnswers {
    answers = List.copyOf(answers);
  }

  public record GradedAnswer(String question, String text, List<String> makes) {}

  public static GradedAnswers load(Path file) {
    return EvalFiles.read(file, GradedAnswers.class);
  }

  public List<String> problemsWith(Course course) {
    return answers.stream().flatMap(answer -> problems(answer, course)).toList();
  }

  private static Stream<String> problems(GradedAnswer answer, Course course) {
    return EvalFiles.question(course, answer.question())
        .map(question -> EvalFiles.foreignKeyPoints(question, answer.makes()).stream())
        .orElseGet(() -> Stream.of("the course has no question " + answer.question()));
  }
}
