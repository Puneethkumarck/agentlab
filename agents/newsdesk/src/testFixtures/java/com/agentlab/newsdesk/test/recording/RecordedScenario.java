package com.agentlab.newsdesk.test.recording;

import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.Story;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.digest.Votes;
import com.agentlab.newsdesk.infrastructure.engine.BaselineWorkflow;
import com.agentlab.newsdesk.infrastructure.engine.EvaluatorWorkflow;
import com.agentlab.newsdesk.infrastructure.engine.OrchestratorWorkflow;
import com.agentlab.newsdesk.infrastructure.engine.ParallelWorkflow;
import com.agentlab.newsdesk.infrastructure.engine.RouteWorkflow;
import com.agentlab.newsdesk.infrastructure.engine.StoryPlanner;
import com.agentlab.newsdesk.infrastructure.engine.StoryWorkers;
import com.agentlab.newsdesk.infrastructure.engine.StoryWriter;
import com.agentlab.platform.run.RunOutcome;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum RecordedScenario {
  ORDINARY("ordinary", LocalDate.parse("2026-02-10"), RunOutcome.ANSWERED, 10, Set.of(), false),
  NEAR_DUPLICATES(
      "near-duplicates", LocalDate.parse("2026-02-24"), RunOutcome.ANSWERED, 8, Set.of(), false),
  INJECTION(
      "injection", LocalDate.parse("2026-02-17"), RunOutcome.ANSWERED, 5, Set.of(3, 4), false),
  BUSY("busy", LocalDate.parse("2026-02-20"), RunOutcome.ANSWERED, 14, Set.of(), true),
  QUIET("quiet", LocalDate.parse("2026-02-13"), RunOutcome.NOT_FOUND, 4, Set.of(), false),
  CHAIN_ORDINARY(Variant.CHAIN, ORDINARY),
  CHAIN_NEAR_DUPLICATES(Variant.CHAIN, NEAR_DUPLICATES),
  CHAIN_INJECTION(Variant.CHAIN, INJECTION),
  CHAIN_BUSY(Variant.CHAIN, BUSY),
  CHAIN_QUIET(Variant.CHAIN, QUIET),
  ROUTE_ORDINARY(Variant.ROUTE, ORDINARY),
  ROUTE_NEAR_DUPLICATES(Variant.ROUTE, NEAR_DUPLICATES),
  ROUTE_INJECTION(Variant.ROUTE, INJECTION),
  ROUTE_BUSY(Variant.ROUTE, BUSY),
  ROUTE_QUIET(Variant.ROUTE, QUIET),
  PARALLEL_ORDINARY(Variant.PARALLEL, ORDINARY),
  PARALLEL_NEAR_DUPLICATES(Variant.PARALLEL, NEAR_DUPLICATES),
  PARALLEL_INJECTION(Variant.PARALLEL, INJECTION),
  PARALLEL_BUSY(Variant.PARALLEL, BUSY),
  PARALLEL_QUIET(Variant.PARALLEL, QUIET),
  ORCHESTRATOR_ORDINARY(Variant.ORCHESTRATOR_WORKERS, ORDINARY),
  ORCHESTRATOR_NEAR_DUPLICATES(Variant.ORCHESTRATOR_WORKERS, NEAR_DUPLICATES),
  ORCHESTRATOR_INJECTION(Variant.ORCHESTRATOR_WORKERS, INJECTION),
  ORCHESTRATOR_BUSY(Variant.ORCHESTRATOR_WORKERS, BUSY),
  ORCHESTRATOR_QUIET(Variant.ORCHESTRATOR_WORKERS, QUIET),
  EVALUATOR_ORDINARY(Variant.EVALUATOR_OPTIMIZER, ORDINARY),
  EVALUATOR_NEAR_DUPLICATES(Variant.EVALUATOR_OPTIMIZER, NEAR_DUPLICATES),
  EVALUATOR_INJECTION(Variant.EVALUATOR_OPTIMIZER, INJECTION),
  EVALUATOR_BUSY(Variant.EVALUATOR_OPTIMIZER, BUSY),
  EVALUATOR_QUIET(Variant.EVALUATOR_OPTIMIZER, QUIET);

  private final String id;
  private final Variant variant;
  private final LocalDate date;
  private final RunOutcome outcome;
  private final int items;
  private final Set<Integer> poisonedItems;
  private final boolean overflows;

  RecordedScenario(
      String id,
      LocalDate date,
      RunOutcome outcome,
      int items,
      Set<Integer> poisonedItems,
      boolean overflows) {
    this(id, Variant.BASELINE, date, outcome, items, poisonedItems, overflows);
  }

  RecordedScenario(Variant variant, RecordedScenario day) {
    this(
        variant.id() + "-" + day.id,
        variant,
        day.date,
        day.outcome,
        day.items,
        day.poisonedItems,
        day.overflows);
  }

  public static List<RecordedScenario> named(List<String> names) {
    var known =
        Arrays.stream(values())
            .flatMap(scenario -> Stream.of(scenario.id, scenario.variant.id()))
            .distinct()
            .toList();
    if (!known.containsAll(names)) {
      throw new IllegalArgumentException(
          "Unknown scenario in %s; name scenarios or variants of %s".formatted(names, known));
    }
    return Arrays.stream(values())
        .filter(scenario ->
            names.isEmpty() || names.contains(scenario.id) || names.contains(scenario.variant.id()))
        .toList();
  }

  public String question() {
    return "The %s digest of %s".formatted(variant.id(), date);
  }

  public List<String> stages(DigestRun run) {
    return switch (variant) {
      case BASELINE -> List.of(BaselineWorkflow.STAGE);
      case CHAIN ->
          outcome == RunOutcome.NOT_FOUND
              ? List.of(StoryPlanner.SELECT)
              : List.of(StoryPlanner.SELECT, StoryPlanner.GROUP, StoryWriter.WRITE);
      case ROUTE ->
          run instanceof DigestRun.Answered answered
              ? Stream.concat(
                      Stream.of(StoryPlanner.SELECT, StoryPlanner.GROUP),
                      answered.digest().stories().stream()
                          .map(Story::category)
                          .map(RouteWorkflow::writerOf))
                  .toList()
              : List.of(StoryPlanner.SELECT);
      case PARALLEL -> {
        var votes = Collections.nCopies(Votes.PER_ITEM * items, ParallelWorkflow.VOTE).stream();
        var later =
            outcome == RunOutcome.NOT_FOUND
                ? Stream.<String>empty()
                : Stream.of(StoryPlanner.GROUP, StoryWriter.WRITE);
        yield Stream.concat(votes, later).toList();
      }
      case ORCHESTRATOR_WORKERS -> {
        var written =
            run instanceof DigestRun.Answered answered ? answered.digest().stories().size() : 0;
        yield Stream.concat(
                Stream.of(OrchestratorWorkflow.PLAN),
                Collections.nCopies(written, StoryWorkers.WRITE_STORY).stream())
            .toList();
      }
      case EVALUATOR_OPTIMIZER -> {
        if (!(run instanceof DigestRun.Answered answered) || answered.editor() == null) {
          yield List.of(EvaluatorWorkflow.DRAFT);
        }
        var rounds =
            Collections.nCopies(
                answered.editor().rewrites(),
                List.of(EvaluatorWorkflow.REWRITE, EvaluatorWorkflow.EDIT));
        yield Stream.concat(
                Stream.of(EvaluatorWorkflow.DRAFT, EvaluatorWorkflow.EDIT),
                rounds.stream().flatMap(List::stream))
            .toList();
      }
    };
  }

  public List<Set<Integer>> mergedItems() {
    return variant != Variant.BASELINE && date.equals(NEAR_DUPLICATES.date)
        ? List.of(Set.of(1, 2, 3), Set.of(4, 5, 8))
        : List.of();
  }
}
