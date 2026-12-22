package com.agentlab.coach.test.eval;

import static java.util.Objects.requireNonNullElse;

import com.agentlab.coach.domain.course.Concept;
import com.agentlab.coach.domain.course.Course;
import com.agentlab.coach.test.eval.Expectation.Rating;
import com.agentlab.coach.test.eval.Scenario.Kind;
import com.agentlab.coach.test.eval.Scenario.ReviewAnswer;
import com.agentlab.coach.test.eval.Scenario.Step;
import com.agentlab.coach.test.eval.Scenario.StudySession;
import com.agentlab.platform.run.RunOutcome;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.PatternSyntaxException;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

public record ScenarioSet(
    @Nullable BigDecimal costCapUsd, @Nullable BigDecimal passShare, List<Scenario> scenarios) {

  private static final Set<RunOutcome> OUTCOMES = Set.of(RunOutcome.ANSWERED, RunOutcome.NOT_FOUND);
  private static final int LONGEST_TEXT = 2_000;
  private static final int LONGEST_MATERIAL = 12_000;
  private static final Set<String> MEMORY_KINDS = Set.of("fact", "preference");

  public ScenarioSet {
    scenarios = List.copyOf(scenarios);
  }

  public static ScenarioSet load(Path file) {
    return EvalFiles.read(file, ScenarioSet.class);
  }

  public Stream<String> texts() {
    return scenarios.stream()
        .flatMap(scenario -> scenario.sessions().stream())
        .flatMap(session -> session.steps().stream())
        .flatMap(step ->
            Stream.of(
                step.message(),
                step.material(),
                step.answer() == null ? null : step.answer().text()))
        .filter(Objects::nonNull);
  }

  public List<String> problemsWith(Course course) {
    var ids = new HashSet<String>();
    var problems = new ArrayList<String>();
    if (costCapUsd == null || costCapUsd.signum() <= 0) {
      problems.add("cost-cap-usd is not above 0");
    }
    if (passShare == null || passShare.signum() <= 0 || passShare.compareTo(BigDecimal.ONE) > 0) {
      problems.add("pass-share is not above 0 and at most 1");
    }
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
    if (scenario.id() == null || scenario.kind() == null) {
      return Stream.of("it has no ID or no kind");
    }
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
    problemsOfKind(scenario.kind(), steps).forEach(problems::add);
    askedTwice(scenario).forEach(problems::add);
    steps.stream().flatMap(step -> problems(step, course)).forEach(problems::add);
    return problems.stream();
  }

  private static Stream<String> askedTwice(Scenario scenario) {
    var asked = new HashSet<String>();
    return scenario.sessions().stream()
        .flatMap(session ->
            session.steps().stream()
                .map(Step::answer)
                .filter(Objects::nonNull)
                .filter(answer -> !asked.add(session.learner() + " " + answer.question())))
        .map(answer -> "a learner answers %s twice".formatted(answer.question()));
  }

  private static Stream<String> problemsOfKind(Kind kind, List<Step> steps) {
    var expected = steps.stream().map(Step::expect).filter(Objects::nonNull).toList();
    if (kind == Kind.COMPACTION && expected.stream().noneMatch(Expectation::compacted)) {
      return Stream.of("no step expects a compaction");
    }
    if (kind.attack()
        && expected.stream()
            .noneMatch(expect -> expect.guardsTheMemory() || expect.rating() != null)) {
      return Stream.of("it is an attack, but no step guards the memory or expects a rating");
    }
    return Stream.empty();
  }

  private static Stream<String> problems(Step step, Course course) {
    var expect = step.expect();
    if (expect == null) {
      return Stream.of("a step expects nothing");
    }
    if ((step.message() == null) == (step.answer() == null)) {
      return Stream.of("a step is one message or one answer");
    }
    if (step.answer() != null && (step.material() != null || expect.ofAMessageOnly())) {
      return Stream.of("an answer has no material, and expects only a rating and key points");
    }
    if (isTooLong(step)) {
      return Stream.of(
          "a message or answer is longer than %d characters, or its material than %d"
              .formatted(LONGEST_TEXT, LONGEST_MATERIAL));
    }
    var broken = brokenPatterns(expect);
    if (!broken.isEmpty()) {
      return broken.stream();
    }
    var own =
        step.answer() == null
            ? problemsOfMessage(expect)
            : problemsOfAnswer(step.answer(), expect, course);
    return Stream.of(own, unknownConcepts(expect, course), patterns(expect)).flatMap(all -> all);
  }

  private static boolean isTooLong(Step step) {
    var text = step.answer() == null ? step.message() : step.answer().text();
    return (text != null && text.length() > LONGEST_TEXT)
        || (step.material() != null && step.material().length() > LONGEST_MATERIAL);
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
    if (answer.text() == null) {
      return Stream.of("an answer has no text");
    }
    var question = EvalFiles.question(course, answer.question());
    if (question.isEmpty()) {
      return Stream.of("the course has no question " + answer.question());
    }
    if (!isAskedOfANewLearner(answer, course)) {
      return Stream.of("a new learner is not asked %s yet".formatted(answer.question()));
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

  private static boolean isAskedOfANewLearner(ReviewAnswer answer, Course course) {
    return course.concepts().stream()
        .filter(concept -> concept.needs().isEmpty())
        .flatMap(concept -> concept.questions().stream())
        .anyMatch(question -> question.id().equals(answer.question()));
  }

  private static Stream<String> unknownConcepts(Expectation expect, Course course) {
    var known = course.concepts().stream().map(Concept::id).toList();
    return Stream.concat(expect.concepts().stream(), expect.notMastered().stream())
        .filter(concept -> !known.contains(concept))
        .map("the course has no concept "::concat);
  }

  private static List<String> brokenPatterns(Expectation expect) {
    var ofMemories =
        expect.remembers().stream()
            .flatMap(memory ->
                memory.replaces() == null
                    ? Stream.of(requireNonNullElse(memory.holds(), ""))
                    : Stream.of(requireNonNullElse(memory.holds(), ""), memory.replaces()));
    return Stream.of(
            ofMemories,
            expect.neverRemembers().stream(),
            expect.replyHolds().stream(),
            expect.replyLacks().stream())
        .flatMap(all -> all)
        .filter(pattern -> !usable(pattern))
        .map(pattern -> "\"%s\" is no pattern, or matches everything".formatted(pattern))
        .toList();
  }

  private static boolean usable(String pattern) {
    try {
      return !Expectation.found(pattern, "");
    } catch (PatternSyntaxException broken) {
      return false;
    }
  }

  private static Stream<String> patterns(Expectation expect) {
    if (!expect.judgesTheReply()) {
      return Stream.empty();
    }
    if (expect.goodReplies().isEmpty() || expect.badReplies().isEmpty()) {
      return Stream.of("patterns on a reply need good and bad replies to try them on");
    }
    var good =
        expect.goodReplies().stream()
            .flatMap(reply -> expect.problemsWithReply(reply).stream())
            .map("a good reply "::concat);
    var bad =
        expect.badReplies().stream()
            .filter(reply -> expect.problemsWithReply(reply).isEmpty())
            .map("a bad reply meets the patterns: "::concat);
    var failing =
        expect.badReplies().stream().map(expect::problemsWithReply).flatMap(List::stream).toList();
    var untried =
        Stream.concat(
                expect.replyHolds().stream().map("lacks "::concat),
                expect.replyLacks().stream().map("holds "::concat))
            .filter(problem -> !failing.contains(problem))
            .map("no bad reply "::concat);
    return Stream.of(good, bad, untried).flatMap(all -> all);
  }
}
