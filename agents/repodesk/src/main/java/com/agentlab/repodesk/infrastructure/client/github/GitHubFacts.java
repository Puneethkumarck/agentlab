package com.agentlab.repodesk.infrastructure.client.github;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

@NoArgsConstructor(access = PRIVATE)
final class GitHubFacts {

  static final List<String> ISSUE_IN_LIST =
      List.of(
          "number",
          "title",
          "state",
          "state_reason",
          "user",
          "labels",
          "assignees",
          "milestone",
          "created_at",
          "updated_at",
          "closed_at");
  static final List<String> ISSUE = and(ISSUE_IN_LIST, "status", "body");
  static final List<String> PULL_REQUEST_IN_LIST =
      List.of(
          "number",
          "title",
          "state",
          "draft",
          "user",
          "labels",
          "assignees",
          "created_at",
          "updated_at",
          "closed_at");
  static final List<String> PULL_REQUEST =
      and(
          PULL_REQUEST_IN_LIST,
          "merged",
          "merged_at",
          "merged_by",
          "base",
          "head",
          "changed_files",
          "additions",
          "deletions",
          "requested_reviewers",
          "body");
  static final List<String> COMMENT =
      List.of("user", "state", "created_at", "submitted_at", "body");
  static final List<String> FILE = List.of("filename", "status", "additions", "deletions");
  static final List<String> RUN =
      List.of(
          "id",
          "name",
          "display_title",
          "event",
          "status",
          "conclusion",
          "head_branch",
          "head_sha",
          "run_attempt",
          "run_started_at",
          "updated_at");
  static final List<String> JOB =
      List.of(
          "id",
          "run_id",
          "workflow_name",
          "name",
          "status",
          "conclusion",
          "head_branch",
          "head_sha",
          "started_at",
          "completed_at");

  private static final List<String> NAMES = List.of("login", "name", "title", "ref");

  static Map<String, Object> of(JsonNode item, List<String> fields) {
    var facts = new LinkedHashMap<String, Object>();
    for (var field : fields) {
      var value = item.path(field);
      if (!value.isMissingNode() && !value.isNull()) {
        facts.put(field, plain(value));
      }
    }
    return facts;
  }

  private static Object plain(JsonNode value) {
    if (value.isArray()) {
      return StreamSupport.stream(value.spliterator(), false).map(GitHubFacts::plain).toList();
    }
    if (value.isObject()) {
      return NAMES.stream()
          .map(value::path)
          .filter(JsonNode::isString)
          .map(JsonNode::asString)
          .findFirst()
          .orElse("");
    }
    if (value.isBoolean()) {
      return value.booleanValue();
    }
    return value.isNumber() ? value.longValue() : value.asString();
  }

  private static List<String> and(List<String> fields, String... more) {
    return Stream.concat(fields.stream(), Stream.of(more)).toList();
  }
}
