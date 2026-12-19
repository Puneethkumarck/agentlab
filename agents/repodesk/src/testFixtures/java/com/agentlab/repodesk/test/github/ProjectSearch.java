package com.agentlab.repodesk.test.github;

import com.agentlab.repodesk.test.github.SearchQuery.Qualifier;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

@RequiredArgsConstructor
final class ProjectSearch {

  private final String repository;
  private final boolean ofPullRequests;
  private final Function<Map<String, Object>, List<Map<String, Object>>> commentsOf;

  List<Map<String, Object>> find(List<Map<String, Object>> items, Map<String, Object> arguments) {
    var query = SearchQuery.ofProse(arguments.get("query").toString());
    return items.stream()
        .filter(item -> query.fits(item, this::fits))
        .filter(
            item -> query.hasWordsOf(phrase -> texts(item, query).stream().anyMatch(phrase::isIn)))
        .sorted(order(arguments))
        .toList();
  }

  private static Comparator<Map<String, Object>> order(Map<String, Object> arguments) {
    var field =
        switch (Objects.toString(arguments.get("sort"), "created")) {
          case "created" -> "created_at";
          case "updated" -> "updated_at";
          default -> throw new UnknownQualifierException("sort:" + arguments.get("sort"));
        };
    var oldestFirst =
        Comparator.comparing((Map<String, Object> item) -> text(item, field))
            .thenComparingLong(item -> ((Number) item.get("number")).longValue());
    return "asc".equals(arguments.get("order")) ? oldestFirst : oldestFirst.reversed();
  }

  private List<String> texts(Map<String, Object> item, SearchQuery query) {
    var places =
        query.qualifiers().stream()
            .filter(qualifier -> "in".equals(qualifier.name()))
            .flatMap(qualifier -> List.of(qualifier.value().split(",")).stream())
            .toList();
    var texts = new ArrayList<String>();
    if (places.isEmpty() || places.contains("title")) {
      texts.add(text(item, "title"));
    }
    if (places.isEmpty() || places.contains("body")) {
      texts.add(text(item, "body"));
    }
    if (places.isEmpty() || places.contains("comments")) {
      commentsOf.apply(item).forEach(comment -> texts.add(text(comment, "body")));
    }
    return texts;
  }

  private boolean fits(Map<String, Object> item, Qualifier qualifier) {
    var value = qualifier.value();
    if ("@me".equals(value)) {
      throw new UnknownQualifierException(qualifier.name() + ":@me");
    }
    return switch (qualifier.name()) {
      case "repo" -> value.equalsIgnoreCase(repository);
      case "in" -> true;
      case "is", "type" -> is(item, value.toLowerCase(Locale.ROOT));
      case "state" -> value.equalsIgnoreCase(text(item, "state"));
      case "label" ->
          List.of(value.split(",")).stream().anyMatch(label -> holds(item, "labels", label));
      case "assignee" -> holds(item, "assignees", value);
      case "author" -> value.equalsIgnoreCase(text((Map<?, ?>) item.get("user"), "login"));
      case "milestone" -> value.equalsIgnoreCase(text(item, "milestone"));
      case "no" -> lacks(item, value);
      case "reason" -> value.equalsIgnoreCase(text(item, "state_reason"));
      case "draft" -> value.equals(text(item, "draft"));
      case "base", "head" ->
          item.get(qualifier.name()) instanceof Map<?, ?> branch
              && text(branch, "ref").startsWith(value);
      case "created", "updated", "closed", "merged" ->
          DateRange.holds(value, item.get(qualifier.name() + "_at"));
      default -> throw new UnknownQualifierException(qualifier.name());
    };
  }

  private boolean is(Map<String, Object> item, String value) {
    return switch (value) {
      case "open", "closed" -> value.equals(item.get("state"));
      case "issue" -> !ofPullRequests;
      case "pr" -> ofPullRequests;
      case "merged" -> item.get("merged_at") != null;
      case "unmerged" -> ofPullRequests && item.get("merged_at") == null;
      case "draft" -> Boolean.TRUE.equals(item.get("draft"));
      default -> throw new UnknownQualifierException("is:" + value);
    };
  }

  private static boolean lacks(Map<String, Object> item, String what) {
    return switch (what) {
      case "label" -> ((List<?>) item.getOrDefault("labels", List.of())).isEmpty();
      case "assignee" -> ((List<?>) item.getOrDefault("assignees", List.of())).isEmpty();
      case "milestone" -> text(item, "milestone").isEmpty();
      default -> throw new UnknownQualifierException("no:" + what);
    };
  }

  private static boolean holds(Map<String, Object> item, String field, String name) {
    return ((List<?>) item.getOrDefault(field, List.of()))
        .stream().anyMatch(one -> name.equalsIgnoreCase(one.toString()));
  }

  private static String text(Map<?, ?> item, String field) {
    return Objects.toString(item.get(field), "");
  }
}
