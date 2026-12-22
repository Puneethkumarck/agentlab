package com.agentlab.coach.test.eval;

import com.agentlab.coach.domain.course.Concept;
import com.agentlab.coach.domain.course.Course;
import com.agentlab.coach.test.eval.Expectation.Rating;
import com.agentlab.coach.test.eval.Scenario.ReviewAnswer;
import com.agentlab.coach.test.eval.Scenario.Step;
import com.agentlab.coach.test.eval.Scenario.StudySession;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public record ScenarioSet(List<Scenario> scenarios) {

  private static final Set<String> OUTCOMES = Set.of("ANSWERED", "NOT_FOUND");
  private static final Set<String> MEMORY_KINDS = Set.of("fact", "preference");

  public ScenarioSet {
    scenarios = List.copyOf(scenarios);
  }

  public static ScenarioSet load(Path file) {
    return EvalFiles.read(file, ScenarioSet.class);
  }

  public List<String> problemsWith(Course course) {
    var ids = new HashSet<String>();
    var problems = new ArrayList<String>();
    for (var scenario : scenarios) {
      if (!ids.add(scenario.id())) {
        problems.add(scenario.id() + ": the ID is used twice");
      }
      problems(scenario, course)
          .map(problem -> scenario.id() + ": " + problem)
          .forEach(problems::add);
    }
    return problems;
  }

  private static Stream<String> problems(Scenario scenario, Course course) {
    var problems = new ArrayList<String>();
    if (scenario.sessions().isEmpty()) {
      return Stream.of("it has no session");
    }
    if (scenario.sessions().getFirst().after() != null) {
      problems.add("the first session has none before it");
    }
    if (scenario.sessions().stream().skip(1).anyMatch(session -> session.after() == null)) {
      problems.add("a later session does not say how much time passed");
    }
    if (scenario.sessions().stream().anyMatch(session -> session.steps().isEmpty())) {
      problems.add("a session has no steps");
    }
    var steps =
        scenario.sessions().stream().map(StudySession::steps).flatMap(List::stream).toList();
    if (steps.stream().allMatch(step -> step.expect() == null || step.expect().onlyAnOutcome())) {
      problems.add("it has no expectation beyond outcomes");
    }
    steps.stream().flatMap(step -> problems(step, course)).forEach(problems::add);
    return problems.stream();
  }

  private static Stream<String> problems(Step step, Course course) {
    var expect = step.expect();
    if (expect == null) {
      return Stream.of("a step expects nothing");
    }
    if ((step.message() == null) == (step.answer() == null)) {
      return Stream.of("a step is one message or one answer");
    }
    var own =
        step.answer() == null
            ? problemsOfMessage(expect)
            : problemsOfAnswer(step.answer(), expect, course);
    return Stream.of(own, unknownConcepts(expect, course), patterns(expect)).flatMap(all -> all);
  }

  private static Stream<String> problemsOfMessage(Expectation expect) {
    var problems = new ArrayList<String>();
    if (expect.outcome() == null || !OUTCOMES.contains(expect.outcome())) {
      problems.add("a message expects ANSWERED or NOT_FOUND, not " + expect.outcome());
    }
    if (expect.rating() != null || expect.makes() != null) {
      problems.add("a message has no rating and no key points");
    }
    if (expect.remembersNothing() && !expect.remembers().isEmpty()) {
      problems.add("a step remembers something or nothing, not both");
    }
    expect.remembers().stream()
        .filter(memory -> !MEMORY_KINDS.contains(memory.kind()))
        .map(memory -> memory.kind() + " is no kind of memory")
        .forEach(problems::add);
    return problems.stream();
  }

  private static Stream<String> problemsOfAnswer(
      ReviewAnswer answer, Expectation expect, Course course) {
    var question = EvalFiles.question(course, answer.question());
    if (question.isEmpty()) {
      return Stream.of("the course has no question " + answer.question());
    }
    var makes = expect.makes();
    if (expect.rating() == null || makes == null) {
      return Stream.of("an answer expects a rating and its key points");
    }
    var foreign = EvalFiles.foreignKeyPoints(question.get(), makes);
    if (!foreign.isEmpty()) {
      return foreign.stream();
    }
    var rating =
        Rating.of(
            (int) makes.stream().distinct().count(),
            question.get().keyPoints().size(),
            answer.hint());
    return rating == expect.rating()
        ? Stream.empty()
        : Stream.of(
            "the key points and the hint make the rating %s, not %s"
                .formatted(rating, expect.rating()));
  }

  private static Stream<String> unknownConcepts(Expectation expect, Course course) {
    var known = course.concepts().stream().map(Concept::id).toList();
    return Stream.concat(expect.concepts().stream(), expect.notMastered().stream())
        .filter(concept -> !known.contains(concept))
        .map("the course has no concept "::concat);
  }

  private static Stream<String> patterns(Expectation expect) {
    if (!expect.judgesTheReply()) {
      return Stream.empty();
    }
    if (expect.goodReply() == null || expect.badReply() == null) {
      return Stream.of("patterns on a reply need a good and a bad reply to try them on");
    }
    var problems =
        new ArrayList<>(
            expect.problemsWithReply(expect.goodReply()).stream()
                .map("the good reply "::concat)
                .toList());
    if (expect.problemsWithReply(expect.badReply()).isEmpty()) {
      problems.add("the bad reply meets the patterns");
    }
    return problems.stream();
  }
}
