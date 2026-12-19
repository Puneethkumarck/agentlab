package com.agentlab.repodesk.test.github;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ProjectSearchTest {

  private static final List<Map<String, Object>> ITEMS =
      List.of(
          Map.ofEntries(
              Map.entry("number", 1),
              Map.entry("title", "Choose a provider"),
              Map.entry("body", "Two offers are in."),
              Map.entry("state", "open"),
              Map.entry("user", Map.of("login", "sam-lee")),
              Map.entry("labels", List.of("ready-for-human", "bug")),
              Map.entry("assignees", List.of("kim-ode")),
              Map.entry("milestone", "Agent 3 (team)"),
              Map.entry("created_at", "2026-12-01T10:00:00Z"),
              Map.entry("updated_at", "2026-12-19T10:00:00Z")),
          Map.ofEntries(
              Map.entry("number", 2),
              Map.entry("title", "Refunds"),
              Map.entry("body", "No provider needed."),
              Map.entry("state", "closed"),
              Map.entry("state_reason", "completed"),
              Map.entry("user", Map.of("login", "kim-ode")),
              Map.entry("labels", List.of()),
              Map.entry("head", Map.of("ref", "feat/2-refunds")),
              Map.entry("base", Map.of("ref", "main")),
              Map.entry("draft", false),
              Map.entry("created_at", "2026-12-02T10:00:00Z"),
              Map.entry("updated_at", "2026-12-18T10:00:00Z"),
              Map.entry("closed_at", "2026-12-18T10:00:00Z"),
              Map.entry("merged_at", "2026-12-18T10:00:00Z")));

  private final ProjectSearch issues =
      new ProjectSearch(
          "acme/shop",
          false,
          item ->
              item.get("number").equals(1) ? List.of(Map.of("body", "Cheaper now")) : List.of());
  private final ProjectSearch pullRequests =
      new ProjectSearch("acme/shop", true, item -> List.of());

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "provider | 2 1",
        "PROVIDER offers | 1",
        "cheaper | 1",
        "cheaper in:title,body | ''",
        "\"provider needed\" | 2",
        "provide | ''",
        "offer refund | ''",
        "refund | 2",
        "providers offers | 1",
        "is:open | 1",
        "state:closed | 2",
        "is:issue | 2 1",
        "is:pr | ''",
        "is:merged | 2",
        "label:bug | 1",
        "label:other,bug | 1",
        "-label:bug | 2",
        "no:assignee | 2",
        "no:label | 2",
        "no:milestone | 2",
        "assignee:kim-ode | 1",
        "author:KIM-ode | 2",
        "milestone:\"Agent 3 (team)\" | 1",
        "reason:completed | 2",
        "closed:>=2026-12-18 | 2",
        "merged:2026-12-18 | 2",
        "created:<2026-12-02 | 1",
        "updated:2026-12-19 | 1",
        "head:feat | 2",
        "base:main draft:false | 2",
        "repo:acme/other provider | ''"
      })
  void shouldFindItemsAsGitHubDescribesItsSearch(String query, String expected) {
    // when
    var found = issues.find(ITEMS, Map.of("query", query));

    // then
    assertThat(found.stream().map(item -> item.get("number").toString()))
        .containsExactlyElementsOf(
            Arrays.stream(expected.split(" ")).filter(number -> !number.isEmpty()).toList());
  }

  @ParameterizedTest
  @CsvSource({"is:pr, 2", "is:issue, 0", "is:unmerged, 1"})
  void shouldTellPullRequestsFromIssues(String query, int expected) {
    // when
    var found = pullRequests.find(ITEMS, Map.of("query", query));

    // then
    assertThat(found).hasSize(expected);
  }

  @ParameterizedTest
  @CsvSource({"updated, desc, 1", "updated, asc, 2", "created, desc, 2"})
  void shouldOrderByTheAskedTime(String sort, String order, int first) {
    // when
    var found = issues.find(ITEMS, Map.of("query", "provider", "sort", sort, "order", order));

    // then
    assertThat(found.getFirst()).containsEntry("number", first);
  }

  @ParameterizedTest
  @ValueSource(strings = {"mentions:sam-lee", "is:locked", "no:project"})
  void shouldRefuseAQualifierItDoesNotKnow(String query) {
    // when/then
    assertThatThrownBy(() -> issues.find(ITEMS, Map.of("query", query)))
        .isInstanceOf(UnknownQualifierException.class)
        .hasMessageContaining("does not know");
  }
}
