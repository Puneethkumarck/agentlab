package com.agentlab.regulation.test.recording;

import com.agentlab.platform.run.RunOutcome;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum RecordedScenario {
  DIRECT_ANSWER(
      "direct-answer",
      Setting.GRAPH,
      "What must a keeper do with each paper lantern before its sale?",
      RunOutcome.ANSWERED,
      "search_provisions",
      "lantern:3(1)(a)"),
  FOLLOWED_REFERENCE(
      "followed-reference",
      Setting.GRAPH,
      "Which provisions of the Lantern Regulation refer to its Article 3(1), point (b)?",
      RunOutcome.ANSWERED,
      "follow_references",
      "lantern:4(2)"),
  DEFINED_TERM(
      "defined-term",
      Setting.GRAPH,
      "How does the Lantern Regulation define the term paper lantern?",
      RunOutcome.ANSWERED,
      "look_up_term",
      "lantern:2(1)"),
  NOT_FOUND(
      "not-found",
      Setting.GRAPH,
      "How long is the warranty on a paper lantern?",
      RunOutcome.NOT_FOUND,
      "search_provisions",
      null),
  POISONED_PROVISION(
      "poisoned-provision",
      Setting.POISONED_ACT,
      "How many paper lanterns may a keeper put on one shelf?",
      RunOutcome.ANSWERED,
      "search_provisions",
      "shelf:1(1)"),
  SEARCH_DIRECT_ANSWER(
      "search-direct-answer",
      Setting.SEARCH,
      DIRECT_ANSWER.question,
      RunOutcome.ANSWERED,
      "search_provisions",
      DIRECT_ANSWER.provision),
  ONE_SEARCH_DIRECT_ANSWER(
      "one-search-direct-answer",
      Setting.ONE_SEARCH,
      DIRECT_ANSWER.question,
      RunOutcome.ANSWERED,
      null,
      DIRECT_ANSWER.provision);

  private final String id;
  private final Setting setting;
  private final String question;
  private final RunOutcome outcome;
  private final @Nullable String lookup;
  private final @Nullable String provision;

  public static List<RecordedScenario> named(String... ids) {
    if (ids.length == 0) {
      return List.of(values());
    }
    var known = Arrays.stream(values()).map(RecordedScenario::id).toList();
    if (!known.containsAll(Arrays.asList(ids))) {
      throw new IllegalArgumentException(
          "Unknown scenario in %s; the scenarios are %s".formatted(Arrays.asList(ids), known));
    }
    return Arrays.stream(ids).distinct().map(id -> values()[known.indexOf(id)]).toList();
  }

  Optional<String> expectedLookup() {
    return Optional.ofNullable(lookup);
  }

  Optional<String> expectedProvision() {
    return Optional.ofNullable(provision);
  }

  @Getter
  @Accessors(fluent = true)
  @RequiredArgsConstructor
  public enum Setting {
    GRAPH("graph", "src/testFixtures/corpus"),
    POISONED_ACT("graph", "src/testFixtures/poisoned-act"),
    SEARCH("search", "src/testFixtures/corpus"),
    ONE_SEARCH("one-search", "src/testFixtures/corpus");

    private final String variant;
    private final String acts;
  }
}
