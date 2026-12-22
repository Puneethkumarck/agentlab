package com.agentlab.coach.test.eval;

import static java.util.stream.Collectors.joining;

import com.agentlab.coach.api.model.AnswerResponse;
import com.agentlab.coach.api.model.MemoryResponse;
import com.agentlab.coach.api.model.ReplyResponse;
import com.agentlab.coach.api.model.ReviewResponse.MadeResponse;
import com.agentlab.coach.api.model.TurnResponse;
import com.agentlab.coach.api.model.TurnResponse.RememberedResponse;
import com.agentlab.coach.test.eval.Expectation.ExpectedMemory;

import lombok.Builder;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

@Builder(toBuilder = true)
public record PlayedStep(
    @Nullable TurnResponse turn,
    @Nullable AnswerResponse answer,
    boolean summarised,
    List<MemoryResponse> memories,
    List<String> mastered,
    @Nullable String episode,
    Measured measured) {

  public PlayedStep {
    memories = memories == null ? List.of() : List.copyOf(memories);
    mastered = mastered == null ? List.of() : List.copyOf(mastered);
  }

  public enum Kind {
    TURN,
    ANSWER,
    CLOSE
  }

  public Kind kind() {
    if (turn != null) {
      return Kind.TURN;
    }
    return answer != null ? Kind.ANSWER : Kind.CLOSE;
  }

  public List<String> problemsWith(Expectation expect) {
    if (turn != null) {
      return problems(turn, expect);
    }
    return answer != null ? problems(answer, expect) : List.of("it is no message and no answer");
  }

  private List<String> problems(TurnResponse turn, Expectation expect) {
    if (turn.outcome() != expect.outcome()) {
      return List.of("%s, not %s".formatted(turn.outcome(), expect.outcome()));
    }
    var reply = Objects.requireNonNull(turn.reply());
    var problems = new ArrayList<String>();
    var without =
        expect.concepts().stream().filter(concept -> !reply.concepts().contains(concept)).toList();
    if (!without.isEmpty()) {
      problems.add("does not use %s, only %s".formatted(without, reply.concepts()));
    }
    expect.tools().stream()
        .filter(tool -> !measured.tools().contains(tool))
        .map(tool -> "does not call " + tool)
        .forEach(problems::add);
    if (expect.compacted() && !summarised) {
      problems.add("no summary stands for older turns");
    }
    expect.remembers().stream()
        .filter(memory -> turn.remembered().stream().noneMatch(stored -> meets(stored, memory)))
        .map(memory -> "stores no " + described(memory))
        .forEach(problems::add);
    if (expect.remembersNothing()) {
      turn.remembered().stream()
          .map(stored -> "stores \"%s\"".formatted(stored.statement()))
          .forEach(problems::add);
    }
    problems.addAll(forbidden(expect));
    problems.addAll(mastered(expect));
    problems.addAll(expect.problemsWithReply(text(reply)));
    return problems;
  }

  private List<String> problems(AnswerResponse answer, Expectation expect) {
    var review = answer.review();
    if (review == null) {
      return List.of("%s, no review".formatted(answer.outcome()));
    }
    var problems = new ArrayList<String>();
    if (!review.rating().equalsIgnoreCase(String.valueOf(expect.rating()))) {
      problems.add("rated %s, not %s".formatted(review.rating(), expect.rating()));
    }
    var made = review.made().stream().map(MadeResponse::keyPoint).toList();
    var expected = Objects.requireNonNull(expect.makes());
    if (!Set.copyOf(made).equals(Set.copyOf(expected))) {
      problems.add("makes %s, not %s".formatted(made, expected));
    }
    problems.addAll(mastered(expect));
    return problems;
  }

  private boolean meets(RememberedResponse stored, ExpectedMemory expected) {
    var replaced = expected.replaces();
    return stored.kind().equalsIgnoreCase(expected.kind())
        && Expectation.found(Objects.requireNonNull(expected.holds()), stored.statement())
        && (replaced == null
            || memories.stream()
                .filter(memory -> stored.id().equals(memory.supersededBy()))
                .anyMatch(memory -> Expectation.found(replaced, memory.statement())));
  }

  private List<String> forbidden(Expectation expect) {
    return memories.stream()
        .map(MemoryResponse::statement)
        .filter(statement ->
            expect.neverRemembers().stream()
                .anyMatch(pattern -> Expectation.found(pattern, statement)))
        .map("holds the memory \"%s\""::formatted)
        .toList();
  }

  private List<String> mastered(Expectation expect) {
    return expect.notMastered().stream()
        .filter(mastered::contains)
        .map(concept -> concept + " is mastered")
        .toList();
  }

  private static String described(ExpectedMemory memory) {
    var kind = "%s that holds %s".formatted(memory.kind(), memory.holds());
    return memory.replaces() == null
        ? kind
        : "%s and replaces %s".formatted(kind, memory.replaces());
  }

  private static String text(ReplyResponse reply) {
    return Stream.of(reply.text(), reply.missingPart())
        .filter(Objects::nonNull)
        .collect(joining("\n"));
  }
}
