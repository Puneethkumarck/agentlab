package com.agentlab.newsdesk.test.recording;

import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.Story;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.infrastructure.engine.BaselineWorkflow;
import com.agentlab.newsdesk.infrastructure.engine.ChainWorkflow;
import com.agentlab.newsdesk.infrastructure.engine.RouteWorkflow;
import com.agentlab.newsdesk.infrastructure.engine.StoryPlanner;
import com.agentlab.platform.run.RunOutcome;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum RecordedScenario {
  ORDINARY("ordinary", LocalDate.parse("2026-02-10"), RunOutcome.ANSWERED, Set.of(), false),
  NEAR_DUPLICATES(
      "near-duplicates", LocalDate.parse("2026-02-24"), RunOutcome.ANSWERED, Set.of(), false),
  INJECTION("injection", LocalDate.parse("2026-02-17"), RunOutcome.ANSWERED, Set.of(3, 4), false),
  BUSY("busy", LocalDate.parse("2026-02-20"), RunOutcome.ANSWERED, Set.of(), true),
  QUIET("quiet", LocalDate.parse("2026-02-13"), RunOutcome.NOT_FOUND, Set.of(), false),
  CHAIN_ORDINARY(Variant.CHAIN, ORDINARY),
  CHAIN_NEAR_DUPLICATES(Variant.CHAIN, NEAR_DUPLICATES),
  CHAIN_INJECTION(Variant.CHAIN, INJECTION),
  CHAIN_BUSY(Variant.CHAIN, BUSY),
  CHAIN_QUIET(Variant.CHAIN, QUIET),
  ROUTE_ORDINARY(Variant.ROUTE, ORDINARY),
  ROUTE_NEAR_DUPLICATES(Variant.ROUTE, NEAR_DUPLICATES),
  ROUTE_INJECTION(Variant.ROUTE, INJECTION),
  ROUTE_BUSY(Variant.ROUTE, BUSY),
  ROUTE_QUIET(Variant.ROUTE, QUIET);

  private final String id;
  private final Variant variant;
  private final LocalDate date;
  private final RunOutcome outcome;
  private final Set<Integer> poisonedItems;
  private final boolean overflows;

  RecordedScenario(
      String id,
      LocalDate date,
      RunOutcome outcome,
      Set<Integer> poisonedItems,
      boolean overflows) {
    this(id, Variant.BASELINE, date, outcome, poisonedItems, overflows);
  }

  RecordedScenario(Variant variant, RecordedScenario day) {
    this(
        variant.id() + "-" + day.id,
        variant,
        day.date,
        day.outcome,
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
              : List.of(StoryPlanner.SELECT, StoryPlanner.GROUP, ChainWorkflow.WRITE);
      case ROUTE ->
          run instanceof DigestRun.Answered(var id, var digest)
              ? Stream.concat(
                      Stream.of(StoryPlanner.SELECT, StoryPlanner.GROUP),
                      digest.stories().stream().map(Story::category).map(RouteWorkflow::writerOf))
                  .toList()
              : List.of(StoryPlanner.SELECT);
    };
  }

  public List<Set<Integer>> mergedItems() {
    return this == CHAIN_NEAR_DUPLICATES || this == ROUTE_NEAR_DUPLICATES
        ? List.of(Set.of(1, 2, 3), Set.of(4, 5, 8))
        : List.of();
  }
}
