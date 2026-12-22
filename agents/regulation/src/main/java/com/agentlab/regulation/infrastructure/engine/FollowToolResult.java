package com.agentlab.regulation.infrastructure.engine;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;

import java.util.List;

import org.jspecify.annotations.Nullable;

@Builder(toBuilder = true)
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record FollowToolResult(
    @Nullable List<FollowedResult> results,
    @Nullable List<String> more,
    @Nullable List<DivisionResult> titlesAndChapters,
    @Nullable List<OutsidePlace> outsideActs,
    @Nullable List<String> annexes,
    @Nullable List<String> notRead,
    @Nullable List<String> outsideTheLimit,
    @Nullable Integer leftOut,
    @Nullable String note) {

  public FollowToolResult {
    results = results == null ? List.of() : List.copyOf(results);
    more = more == null ? List.of() : List.copyOf(more);
    titlesAndChapters = titlesAndChapters == null ? List.of() : List.copyOf(titlesAndChapters);
    outsideActs = outsideActs == null ? List.of() : List.copyOf(outsideActs);
    annexes = annexes == null ? List.of() : List.copyOf(annexes);
    notRead = notRead == null ? List.of() : List.copyOf(notRead);
    outsideTheLimit = outsideTheLimit == null ? List.of() : List.copyOf(outsideTheLimit);
  }

  public static FollowToolResult nothing() {
    return FollowToolResult.builder().build();
  }

  public record FollowedResult(
      String address,
      String pinpoint,
      String articleTitle,
      String text,
      boolean shortened,
      List<NamedIn> namedIn) {}

  public record NamedIn(String address, String words) {}

  public record DivisionResult(String name, String heading, List<String> articles) {}

  public record OutsidePlace(String act, String place) {}
}
